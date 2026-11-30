package ru.mesh.foss.data.model

import com.google.gson.annotations.SerializedName

data class SchoolRoundingLimits(
    @SerializedName("rounding_limits_for_estimates_for_3") val three: Double?,
    @SerializedName("rounding_limits_for_estimates_for_4") val four: Double?,
    @SerializedName("rounding_limits_for_estimates_for_5") val five: Double?,
)

data class CreateLessonWork(
    @SerializedName("lesson_schedule_item_id") val lessonId: Long,
    @SerializedName("student_profile_id") val studentId: Long,
    @SerializedName("work_type") val workType: String = "INDEPENDENT_WORK",
    @SerializedName("variant") val variant: Int = 1,
)
data class LessonWork(@SerializedName("id") val id: Long?)
class StorageAccessRequest
data class LessonStorageAccess(
    @SerializedName("file_uuid") val uuid: String?,
    @SerializedName("file_link") val url: String?,
    @SerializedName("token") val token: String?,
)
data class LessonPhoto(
    @SerializedName("file_uuid") val uuid: String,
    @SerializedName("file_name") val name: String,
    @SerializedName("order_number") val order: Int,
    @SerializedName("size") val size: Long,
    @SerializedName("extension") val extension: String,
)
data class LessonPhotos(@SerializedName("files") val files: List<LessonPhoto>)

data class HomeworkCompletion(@SerializedName("success") val success: Boolean? = null)
