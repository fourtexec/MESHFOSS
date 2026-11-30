package ru.mesh.foss.data.api

import retrofit2.Call
import retrofit2.http.*
import ru.mesh.foss.data.model.*

interface SoftSkillsApiService {
    @GET("api/soft_skills/v1/periods")
    fun getPeriods(
        @HeaderMap headers: Map<String, String>,
        @Header("aid") aid: Long? = null,
        @Query("student_person_id") studentPersonId: String
    ): Call<SoftSkillsPeriodsResponseDTO>

    @GET("api/soft_skills/v1/teacherSubjects/forStudent")
    fun getTeacherSubjectsForStudent(
        @HeaderMap headers: Map<String, String>,
        @Header("aid") aid: Long? = null,
        @Query("student_person_id") studentPersonId: String,
        @Query("period_id") periodId: Long
    ): Call<SoftSkillsTeacherSubjectsResponseDTO>

    @GET("api/soft_skills/v1/survey/teacherSurvey")
    fun getTeacherSurvey(
        @HeaderMap headers: Map<String, String>,
        @Header("aid") aid: Long? = null,
        @Query("student_person_id") studentPersonId: String,
        @Query("staff_id") staffId: Long,
        @Query("organization_id") organizationId: Long,
        @Query("period_id") periodId: Long
    ): Call<SoftSkillsTeacherSurveyResponseDTO>

    @GET("api/soft_skills/v1/survey/studentSurvey")
    fun getStudentSurvey(
        @HeaderMap headers: Map<String, String>,
        @Header("aid") aid: Long? = null,
        @Query("student_person_id") studentPersonId: String,
        @Query("organization_id") organizationId: Long,
        @Query("period_id") periodId: Long
    ): Call<SoftSkillsStudentSurveyResponseDTO>

    @GET("api/soft_skills/v1/survey/questionsAnswers")
    fun getQuestionsAnswers(
        @HeaderMap headers: Map<String, String>,
        @Header("aid") aid: Long? = null,
        @Query("parallel") parallel: Int? = null
    ): Call<SoftSkillsQuestionsAnswersResponseDTO>

    @POST("api/soft_skills/v1/survey")
    fun saveSurvey(
        @HeaderMap headers: Map<String, String>,
        @Header("aid") aid: Long? = null,
        @Body body: SoftSkillsSaveSurveyRequestDTO
    ): Call<Unit>

    @DELETE("api/soft_skills/v1/survey/{id}")
    fun deleteSurvey(
        @HeaderMap headers: Map<String, String>,
        @Header("aid") aid: Long? = null,
        @Path("id") surveyId: Long
    ): Call<Unit>
}
