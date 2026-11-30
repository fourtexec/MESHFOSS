package ru.mesh.foss.data.api

import okhttp3.MultipartBody
import retrofit2.Call
import retrofit2.http.*
import ru.mesh.foss.data.model.*

interface DiaryApiService {
    @GET("api/ej/core/family/v1/school_settings/rounding_limits")
    fun roundingLimits(@Query("student_id") studentId: String, @HeaderMap headers: Map<String, String>): Call<SchoolRoundingLimits>

    @POST("api/ej/attachments/v1/student_work")
    fun createLessonWork(@Body body: CreateLessonWork, @HeaderMap headers: Map<String, String>): Call<LessonWork>

    @POST("api/ej/attachments/v1/files/by_student_work/{id}/storage_access")
    fun lessonStorageAccess(@Path("id") work: Long, @Body body: StorageAccessRequest,
                           @HeaderMap headers: Map<String, String>): Call<LessonStorageAccess>

    @Multipart
    @POST
    fun storeLessonPhoto(@Url url: String, @Header("Authorization") authorization: String, @Part content: MultipartBody.Part): Call<Unit>

    @POST("api/ej/attachments/v1/files/by_student_work/{id}")
    fun attachLessonPhotos(@Path("id") work: Long, @Body body: LessonPhotos, @HeaderMap headers: Map<String, String>): Call<Unit>
}
