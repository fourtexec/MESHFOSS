package ru.mesh.foss.data.api

import okhttp3.MultipartBody
import retrofit2.Call
import retrofit2.http.*
import ru.mesh.foss.data.model.*

interface SchoolApiService : StudyServicesApi, StarApiService {
    @GET("api/family/mobile/v1/notifications/search")
    fun eventFeed(@Query("student_id") studentId: String, @HeaderMap headers: Map<String, String>): Call<DiaryFeed>

    @GET("api/ej/core/family/v1/periods_schedules")
    fun schoolPeriods(@Query("student_profile_id") studentId: String, @HeaderMap headers: Map<String, String>): Call<List<SchoolPeriods>>

    @GET("api/ej/core/family/v1/emias_medical_recommendations")
    fun medicalRecords(
        @Query("student_profile_id") studentId: String,
        @Query("person_ids") personId: String,
        @Query("start_date") from: String,
        @Query("end_date") to: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
        @HeaderMap headers: Map<String, String>,
    ): Call<List<MedicalRecord>>

    @GET("api/portfolio/app/persons/{person}/govexams/list")
    fun examResults(@Path("person") personId: String, @HeaderMap headers: Map<String, String>): Call<ExamResults>

    @POST("api/circles/family/v1/circles")
    fun clubs(@Body query: ClubQuery, @HeaderMap headers: Map<String, String>): Call<ClubResults>

    @GET("api/circles/family/v1/circles/ids")
    fun clubById(@Query("ids") id: Long, @HeaderMap headers: Map<String, String>): Call<ClubResults>

    @POST("api/gamification/v1/rewards/search")
    fun gifts(@Body query: GiftQuery, @HeaderMap headers: Map<String, String>): Call<GiftResults>

    @GET("api/profeducation/family/mobile/v1/student-card")
    fun collegeCard(@Query("student_id") studentId: String, @HeaderMap headers: Map<String, String>): Call<CollegeStudentCard>

    @GET("api/family/mobile/v1/lesson_schedule_items/{lesson}")
    fun lessonDetails(
        @Path("lesson") lesson: Long,
        @Query("student_id") studentId: String,
        @Query("person_id") personId: String,
        @Query("type") type: String,
        @HeaderMap headers: Map<String, String>,
    ): Call<LessonDetails>

    @Multipart
    @POST("api/family/mobile/v1/homeworks/{entry}/attachment")
    fun attachHomework(
        @Path("entry") entry: String,
        @Query("type") type: String,
        @Part file: MultipartBody.Part,
        @HeaderMap headers: Map<String, String>,
    ): Call<Unit>
}
