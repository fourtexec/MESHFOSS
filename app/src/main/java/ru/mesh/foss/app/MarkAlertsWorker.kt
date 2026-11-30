package ru.mesh.foss.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import java.util.Calendar
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject
import ru.mesh.foss.R
import ru.mesh.foss.core.*
import ru.mesh.foss.data.AccountRegistry
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.SessionStore

class MarkAlertsWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val context = applicationContext
        val registry = AccountRegistry(context)
        val account = registry.activeScope()
        val store = SessionStore(context, account)
        val student = store.studentId ?: return Result.success()
        val token = store.token ?: return Result.success()
        val options = store.alertOptions
        fun active() = !isStopped && store.markAlertsEnabled && store.studentId == student && !store.token.isNullOrBlank() &&
            registry.activeScope() == account && permitted(context) && !options.quietAt(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        if (!active()) return Result.success()
        val today = MeshCore.today()
        val result = mutableMapOf<String, MarkChanges>()
        val client = MeshClient(token = token, profileId = student, autoRefresh = false)
        val marks = runCatching { MarkChanges.from(client.getEvents(student), store.markHistory(student), options) }
        marks.getOrNull()?.let { result[student] = it }

        if (options.finals || options.deadlines) {
            runCatching { client.getSubjectMarksDetailed(student).objects() }.getOrNull()?.let { subjects ->
                if (options.finals) {
                    val keys = buildList {
                        for (subject in subjects) {
                            val id = subject.optString("subjectId")
                            if (id.isBlank()) continue
                            subject.optString("yearMarkText").takeIf { it.isNotBlank() }?.let { add("$id/year/$it") }
                            for (period in subject.optJSONArray("periods").objects()) {
                                val grade = period.optString("fixedMark")
                                if (grade.isNotBlank()) add("$id/${period.optString("start")}/${period.optString("end")}/${period.optString("title")}/$grade")
                            }
                        }
                    }
                    result["$student/finals"] = MarkChanges.finals(keys, store.markHistory("$student/finals"))
                }
                if (options.deadlines) {
                    val limit = MeshCore.addDays(today, 2)
                    val count = subjects.sumOf { subject ->
                        subject.optJSONArray("marks").objects().count { mark ->
                            val due = mark.optString("pointDeadline")
                            due in today..limit && !mark.optString("markText").endsWith("*")
                        }
                    }
                    reminder(store, "$student/deadline", today, count)?.let { result["$student/deadline"] = it }
                }
            }
        }
        if (options.birthdays && today !in store.markHistory("$student/birthday").orEmpty()) {
            runCatching {
                val uid = client.fetchProfile().optJSONArray("children").objects().firstOrNull { it.optString("id") == student }
                    ?.optString("classUid")?.takeIf { it.isNotBlank() }
                if (uid == null) 0 else client.getClassmates(uid).count { it.birthday == true }
            }.getOrNull()?.let { count ->
                reminder(store, "$student/birthday", today, count)?.let { result["$student/birthday"] = it }
            }
        }
        if (!active() || store.alertOptions != options) return Result.success()
        return try {
            val count = result.values.sumOf { it.count }
            if (count > 0) notify(context, Words.DiaryAlertsCount(count))
            result.forEach { (key, change) -> store.saveMarkHistory(key, change.seen) }
            if (marks.isFailure) Result.retry() else Result.success()
        } catch (_: SecurityException) {
            Result.success()
        }
    }

    private fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else
        (0 until length()).mapNotNull { optJSONObject(it) }

    private fun reminder(store: SessionStore, key: String, today: String, count: Int): MarkChanges? =
        if (count > 0 && today !in store.markHistory(key).orEmpty()) MarkChanges(listOf(today), count) else null

    companion object {
        private const val CHANNEL = "mesh_marks"
        fun permitted(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

        internal fun notify(context: Context, text: String) {
            if (!permitted(context)) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
                NotificationChannel(CHANNEL, Words.MarkAlerts.text, NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(context, 2, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            manager.notify(3102, NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_mesh).setContentTitle(Words.MarkAlerts.text)
                .setContentText(text).setContentIntent(open).setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build())
        }

        fun configure(context: Context, store: SessionStore, enabled: Boolean) {
            store.markAlertsEnabled = enabled
            schedule(context, store)
        }

        internal fun schedule(context: Context, store: SessionStore) {
            val work = WorkManager.getInstance(context)
            if (store.markAlertsEnabled) {
                val request = PeriodicWorkRequestBuilder<MarkAlertsWorker>(store.alertOptions.minutes.toLong(), TimeUnit.MINUTES)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
                work.enqueueUniquePeriodicWork(CHANNEL, ExistingPeriodicWorkPolicy.UPDATE, request)
            } else {
                work.cancelUniqueWork(CHANNEL)
                NotificationManagerCompat.from(context).cancel(3102)
            }
        }
    }
}
