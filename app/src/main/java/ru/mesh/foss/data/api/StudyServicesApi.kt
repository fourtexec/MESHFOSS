package ru.mesh.foss.data.api

import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.*
import ru.mesh.foss.data.model.*

interface StudyServicesApi {
    @GET("api/eventcalendar/v1/api/events")
    fun calendarWeek(@Query("person_ids") person: String, @Query("begin_date") from: String, @Query("end_date") to: String,
        @Query("source_types") sources: String, @HeaderMap headers: Map<String, String>): Call<CalendarWeek>

    @GET("api/portfolio/app/persons/{person}/diagnostic/independent-rating")
    fun diagnosticRank(@Path("person") person: String, @HeaderMap headers: Map<String, String>): Call<PortfolioDiagnosticRatingResponse>

    @GET("api/portfolio/app/portfolio/v2/items/{entity}/{id}")
    fun portfolioDetails(@Path("entity") entity: String, @Path("id") id: Long,
        @HeaderMap headers: Map<String, String>): Call<PortfolioItemDetailResponse>

    @Streaming
    @GET("api/portfolio/app/attachment")
    fun portfolioAttachment(@Query("id") id: Long, @Query("personId") person: String,
        @HeaderMap headers: Map<String, String>): Call<ResponseBody>

    @GET("api/avatarmanagement/v1/{person}")
    fun profileAvatars(@Path("person") person: String, @HeaderMap headers: Map<String, String>): Call<List<ProfileAvatar>>

    @Multipart
    @POST("api/avatarmanagement/v1/{person}")
    fun uploadAvatar(@Path("person") person: String, @Part file: okhttp3.MultipartBody.Part,
        @Part("is_default") makeDefault: okhttp3.RequestBody, @HeaderMap headers: Map<String, String>): Call<ProfileAvatar>

    @DELETE("api/avatarmanagement/v1/{person}/{avatar}")
    fun deleteAvatar(@Path("person") person: String, @Path("avatar") avatar: Long,
        @HeaderMap headers: Map<String, String>): Call<Unit>

    @PATCH("api/avatarmanagement/v1/{person}/{avatar}")
    fun chooseAvatar(@Path("person") person: String, @Path("avatar") avatar: Long,
        @Query("is_default") makeDefault: Boolean, @HeaderMap headers: Map<String, String>): Call<Unit>

    @Streaming
    @GET
    fun avatarImage(@Url url: String): Call<ResponseBody>

    @POST("api/profeducation/family/mobile/v1/student-card/qr")
    fun studentCardQr(@Query("student_id") student: String, @HeaderMap headers: Map<String, String>): Call<StudentCardQrDTO>

    @GET("api/profeducation/family/mobile/v1/attestation")
    fun attestation(@Query("student_id") student: String, @Query("attestation_forms") forms: List<String>,
        @Query("academic_year_id") year: Int?, @Query("is_current_year") current: Boolean?,
        @HeaderMap headers: Map<String, String>): Call<AttestationResponseDTO>

    @Streaming
    @GET("api/profeducation/family/mobile/v1/attestation/file")
    fun attestationFile(@Query("student_id") student: String, @Query("person_id") person: String,
        @Query("school_id") school: Long, @HeaderMap headers: Map<String, String>): Call<ResponseBody>

    @GET("https://uchebnik.mos.ru/api/nsicache/v1/egeoge")
    fun examCatalog(@HeaderMap headers: Map<String, String>): Call<ExamCatalog>

    @GET("api/nsicache/v1/egeoge")
    fun schoolExamCatalog(@HeaderMap headers: Map<String, String>): Call<ExamCatalog>

    @GET("https://uchebnik.mos.ru/egeoge/{exam}.json")
    fun examSubject(@Path("exam") exam: Long): Call<EgeOgeSubjectDetailDTO>

    @GET("https://uchebnik.mos.ru/egeoge/{exam}/{task}.json")
    fun examMaterials(@Path("exam") exam: Long, @Path("task") task: Long): Call<EgeOgeTaskMaterialsDTO>

    @GET("api/exam/v1/rest/secure/challenge/stateexam/{type}/{id}/preview")
    fun materialPreview(@Path("type") type: String, @Path("id") id: Long,
        @HeaderMap headers: Map<String, String>): Call<EgeOgePreviewResponse>

    @GET("api/food/meals/v3/orders")
    fun mealHistory(@Query("clientId") client: String, @Query("from") from: String, @Query("to") to: String,
        @Query("limit") limit: Int, @HeaderMap headers: Map<String, String>): Call<MealHistoryPage>

    @GET("api/food/meals/v3/menu/buffet")
    fun buffet(@Query("clientId") client: String, @Query("from") from: String, @Query("to") to: String,
        @Query("withFoodbox") foodbox: String, @HeaderMap headers: Map<String, String>): Call<BuffetMenu>

    @GET("api/meals/v2/menu/buffet")
    fun buffetLegacy(@Query("onDate") date: String, @Query("personId") person: String,
        @HeaderMap headers: Map<String, String>): Call<BuffetMenu>
}
