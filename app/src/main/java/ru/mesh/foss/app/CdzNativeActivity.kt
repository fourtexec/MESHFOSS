package ru.mesh.foss.app

import ru.mesh.foss.core.UiLanguage
import ru.mesh.foss.core.Words
import ru.mesh.foss.feature.cdz.CdzResultScreen
import ru.mesh.foss.feature.cdz.CdzResultViewModel

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider

/** Просмотр сохранённого сервером результата ЦДЗ. */
class CdzNativeActivity : FragmentActivity() {

    companion object {
        private const val EXTRA_URL = "url"
        private const val EXTRA_TITLE = "title"

        fun intent(context: Context, url: String, title: String?): Intent =
            Intent(context, CdzNativeActivity::class.java)
                .putExtra(EXTRA_URL, url)
                .putExtra(EXTRA_TITLE, title)

        /** `/exam/challenge/{cid}/attempt/{aid}` — страница результата, не запуска. */
        fun isResultUrl(url: String): Boolean {
            val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return false
            return uri.scheme.equals("https", true) && uri.host.equals("uchebnik.mos.ru", true) &&
                uri.userInfo == null && uri.port in listOf(-1, 443) &&
                Regex("/exam/challenge/[0-9]+/attempt/[0-9]+/?").matches(uri.path.orEmpty())
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(UiLanguage.context(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        if (isResultUrl(url)) {
            title = Words.CdzResult.text
            val viewModel = ViewModelProvider(
                this,
                CdzResultViewModel.Factory(app = application, url = url),
            )[CdzResultViewModel::class.java]
            setContent {
                MeshRankerTheme {
                    CdzResultScreen(
                        viewModel = viewModel,
                        onClose = { finish() },
                    )
                }
            }
            return
        }

        finish()
    }
}
