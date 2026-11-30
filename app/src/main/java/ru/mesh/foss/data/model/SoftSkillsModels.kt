package ru.mesh.foss.data.model

import com.google.gson.annotations.SerializedName

data class SoftSkillsPeriodDTO(
    @SerializedName("period_id") val periodId: Long = 0L,
    @SerializedName("period_name") val periodName: String? = null,
    @SerializedName("exist_teacher_answer") val existTeacherAnswer: Boolean = false,
    @SerializedName("exist_student_answer") val existStudentAnswer: Boolean = false,
    @SerializedName("is_current") val isCurrent: Boolean = false,
    @SerializedName("begin_date") val beginDate: String? = null,
    @SerializedName("end_date") val endDate: String? = null
)

data class SoftSkillsPeriodsResponseDTO(
    @SerializedName("periods") val periods: List<SoftSkillsPeriodDTO>? = null,
    @SerializedName("student_person_id") val studentPersonId: String? = null,
    @SerializedName("academic_year_id") val academicYearId: Long? = null,
    @SerializedName("academic_year_name") val academicYearName: String? = null
)

data class SoftSkillsSubjectDTO(
    @SerializedName("subject_id") val subjectId: Long = 0L,
    @SerializedName("subject_name") val subjectName: String? = null
)

data class SoftSkillsTeacherDTO(
    @SerializedName("staff_id") val staffId: Long = 0L,
    @SerializedName("organization_id") val organizationId: Long = 0L,
    @SerializedName("subjects") val subjects: List<SoftSkillsSubjectDTO>? = null,
    @SerializedName("teacher_fio") val teacherFio: String? = null
)

data class SoftSkillsTeacherSubjectsResponseDTO(
    @SerializedName("teachers") val teachers: List<SoftSkillsTeacherDTO>? = null,
    @SerializedName("student_person_id") val studentPersonId: String? = null,
    @SerializedName("academic_year_id") val academicYearId: Long? = null,
    @SerializedName("academic_year_name") val academicYearName: String? = null
)

data class SoftSkillsResultItemDTO(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("question_id") val questionId: Long = 0L,
    @SerializedName("question") val question: String? = null,
    @SerializedName("question_number") val questionNumber: Int = 0,
    @SerializedName("answer_id") val answerId: Long = 0L,
    @SerializedName("answer") val answer: String? = null,
    @SerializedName("answer_weight") val answerWeight: Int = 0
)

data class SoftSkillsGroupResultDTO(
    @SerializedName("question_group_id") val questionGroupId: Long = 0L,
    @SerializedName("question_group_number") val questionGroupNumber: Int = 0,
    @SerializedName("question_group_name") val questionGroupName: String? = null,
    @SerializedName("questions") val questions: List<SoftSkillsResultItemDTO>? = null
)

data class SoftSkillsTeacherSurveyResponseDTO(
    @SerializedName("academic_year_id") val academicYearId: Long? = null,
    @SerializedName("academic_year_name") val academicYearName: String? = null,
    @SerializedName("period_id") val periodId: Long? = null,
    @SerializedName("period_name") val periodName: String? = null,
    @SerializedName("staff_id") val staffId: Long = 0L,
    @SerializedName("organization_id") val organizationId: Long = 0L,
    @SerializedName("survey_id") val surveyId: Long? = null,
    @SerializedName("teacher_results") val teacherResults: List<SoftSkillsGroupResultDTO>? = null
)

data class SoftSkillsStudentSurveyResponseDTO(
    @SerializedName("academic_year_id") val academicYearId: Long? = null,
    @SerializedName("academic_year_name") val academicYearName: String? = null,
    @SerializedName("period_id") val periodId: Long? = null,
    @SerializedName("period_name") val periodName: String? = null,
    @SerializedName("organization_id") val organizationId: Long = 0L,
    @SerializedName("survey_id") val surveyId: Long? = null,
    @SerializedName("student_results") val studentResults: List<SoftSkillsGroupResultDTO>? = null
)

data class SoftSkillsQuestionTemplateDTO(
    @SerializedName("question_id") val questionId: Long = 0L,
    @SerializedName("question") val question: String? = null,
    @SerializedName("question_number") val questionNumber: Int = 0
)

data class SoftSkillsQuestionGroupTemplateDTO(
    @SerializedName("question_group_id") val questionGroupId: Long = 0L,
    @SerializedName("question_group_number") val questionGroupNumber: Int = 0,
    @SerializedName("question_group_name") val questionGroupName: String? = null,
    @SerializedName("questions") val questions: List<SoftSkillsQuestionTemplateDTO>? = null
)

data class SoftSkillsAnswerOptionDTO(
    @SerializedName("answer_id") val answerId: Long = 0L,
    @SerializedName("answer") val answer: String? = null,
    @SerializedName("answer_weight") val answerWeight: Int = 0
)

data class SoftSkillsQuestionsAnswersResponseDTO(
    @SerializedName("question_groups") val questionGroups: List<SoftSkillsQuestionGroupTemplateDTO>? = null,
    @SerializedName("total_questions_count") val totalQuestionsCount: Int = 0,
    @SerializedName("answers") val answers: List<SoftSkillsAnswerOptionDTO>? = null
)

data class SoftSkillsAnswerInputDTO(
    @SerializedName("question_id") val questionId: Long,
    @SerializedName("answer_id") val answerId: Long
)

data class SoftSkillsSaveSurveyRequestDTO(
    @SerializedName("student_person_id") val studentPersonId: String,
    @SerializedName("period_id") val periodId: Long,
    @SerializedName("answers") val answers: List<SoftSkillsAnswerInputDTO>
)
