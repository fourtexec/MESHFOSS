package ru.mesh.foss.data.model

import com.google.gson.*
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import java.lang.reflect.Type

data class StudentCardQrDTO(
    @SerializedName("qr_code") val qrCode: String? = null,
    @SerializedName("qr_url") val qrUrl: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null,
    @SerializedName("ttl_seconds") val ttlSeconds: Int? = null
)

data class AttestationMarkDTO(
    @SerializedName("final_mark_id") val finalMarkId: Long? = null,
    @SerializedName("value") val value: Int? = null,
    @SerializedName("attested") val attested: Boolean? = null,
    @SerializedName("grade_system_type") val gradeSystemType: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("academic_debt") val academicDebt: Boolean? = null,
    @SerializedName("academic_debt_final_mark_id") val academicDebtFinalMarkId: Long? = null,
    @SerializedName("is_good_reason") val isGoodReason: Boolean? = null
)

data class AttestationSubjectDTO(
    @SerializedName("subject_id") val subjectId: Long? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("hours") val hours: Int? = null,
    @SerializedName("mark") val mark: AttestationMarkDTO? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("teachers") val teachers: List<String>? = null,
    @SerializedName("theme") val theme: String? = null
)

data class AttestationFormDTO(
    @SerializedName("attestation_form_name") val attestationFormName: String? = null,
    @SerializedName("subjects") val subjects: List<AttestationSubjectDTO>? = null
)

data class AttestationSemesterDTO(
    @SerializedName("academic_year_id") val academicYearId: Int? = null,
    @SerializedName("attestation_periods_id") val attestationPeriodsId: Long? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("attestation_forms") val attestationForms: List<AttestationFormDTO>? = null
)

data class AttestationYearDTO(
    @SerializedName("academic_year_name") val academicYearName: String? = null,
    @SerializedName("class_level_name") val classLevelName: String? = null,
    @SerializedName("class_level_id") val classLevelId: Int? = null,
    @SerializedName("academic_year_id") val academicYearId: Int? = null,
    @SerializedName("is_current_year") val isCurrentYear: Boolean? = null
)

data class AttestationGiaFormDTO(
    @SerializedName("subject_id") val subjectId: Long? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("mark") val mark: AttestationMarkDTO? = null,
    @SerializedName("exam_commission_chairman_name") val examCommissionChairmanName: String? = null,
    @SerializedName("supervisor_name") val supervisorName: String? = null,
    @SerializedName("theme") val theme: String? = null,
    @SerializedName("defense_date") val defenseDate: String? = null,
    @SerializedName("exam_date") val examDate: String? = null,
    @SerializedName("order_date") val orderDate: String? = null,
    @SerializedName("exam_protocol_id") val examProtocolId: Long? = null
)

data class AttestationDiplomaDTO(
    @SerializedName("commission_decision_date") val commissionDecisionDate: String? = null,
    @SerializedName("issue_date") val issueDate: String? = null,
    @SerializedName("qualification_name") val qualificationName: String? = null,
    @SerializedName("registration_number") val registrationNumber: String? = null
)

data class AttestationGiaDTO(
    @SerializedName("academic_year_id") val academicYearId: Int? = null,
    @SerializedName("gia_forms") val giaForms: List<AttestationGiaFormDTO>? = null,
    @SerializedName("diploma") val diploma: AttestationDiplomaDTO? = null
)

data class AttestationResponseDTO(
    @SerializedName("semesters") val semesters: List<AttestationSemesterDTO>? = null,
    @SerializedName("years") val years: List<AttestationYearDTO>? = null,
    @SerializedName("gia") val gia: AttestationGiaDTO? = null
)

data class EgeOgeLevelDTO(
    @SerializedName("levelId") val levelId: Int? = null,
    @SerializedName("levelName") val levelName: String? = null,
    @SerializedName("exam") val exam: List<EgeOgeExamDTO>? = null
)

data class EgeOgeExamDTO(
    @SerializedName("examId") val examId: Long = 0L,
    @SerializedName("examName") val examName: String = "",
    @SerializedName("examRequired") val examRequired: Boolean? = null,
    @SerializedName("levelName") val levelName: String? = null,
    @SerializedName("tasks") val tasks: List<EgeOgeTaskDTO>? = null
)

data class EgeOgeSubjectDetailDTO(
    @SerializedName("examId") val examId: Long? = null,
    @SerializedName("examName") val examName: String? = null,
    @SerializedName("tasks") val tasks: List<EgeOgeTaskDTO>? = null,
    @SerializedName("materials") val materials: List<EgeOgeMaterialRefDTO>? = null
)

data class EgeOgeTaskDTO(
    @SerializedName("taskId") val taskId: Long? = null,
    @SerializedName("id") val id: Long? = null,
    @SerializedName("taskNumber") val taskNumber: Int? = null,
    @SerializedName("number") val number: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null
) {
    val effectiveId: Long
        get() = taskId ?: id ?: 0L

}

data class EgeOgeTaskMaterialsDTO(
    @SerializedName("taskNumber") val taskNumber: Int? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("videoMaterials") val videoMaterials: List<EgeOgeMaterialRefDTO>? = null,
    @SerializedName("workbookMaterial") val workbookMaterial: EgeOgeMaterialRefDTO? = null,
    @SerializedName("executionMaterial") val executionMaterial: EgeOgeMaterialRefDTO? = null,
    @SerializedName("testMaterials") val testMaterials: List<EgeOgeMaterialRefDTO>? = null
)

data class EgeOgeMaterialRefDTO(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("materialId") val materialId: Long? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("materialType") val materialType: String? = null
) {
    val effectiveId: Long
        get() = materialId ?: id ?: 0L

}

data class EgeOgePreviewResponse(
    @SerializedName("url") val url: String? = null,
    @SerializedName("previewUrl") val previewUrl: String? = null
)

@JsonAdapter(ExamCatalogAdapter::class)
data class ExamCatalog(@SerializedName("levels") val levels: List<EgeOgeLevelDTO>)

class ExamCatalogAdapter : JsonDeserializer<ExamCatalog> {
    override fun deserialize(json: JsonElement, type: Type, context: JsonDeserializationContext): ExamCatalog {
        val levels = if (json.isJsonArray) json.asJsonArray.toList() else listOf(json)
        return ExamCatalog(levels.filter { it.isJsonObject }.map { context.deserialize(it, EgeOgeLevelDTO::class.java) })
    }
}

data class BuffetDish(
    @SerializedName(value = "name", alternate = ["title"]) val name: String?,
    @SerializedName("price") val price: Long?,
    @SerializedName("categoryName") val category: String?,
)

@JsonAdapter(BuffetMenuAdapter::class)
data class BuffetMenu(@SerializedName("dishes") val dishes: List<BuffetDish>)

class BuffetMenuAdapter : JsonDeserializer<BuffetMenu> {
    override fun deserialize(json: JsonElement, type: Type, context: JsonDeserializationContext): BuffetMenu {
        val dishes = mutableListOf<BuffetDish>()
        fun collect(node: JsonElement) {
            if (node.isJsonArray) {
                node.asJsonArray.forEach(::collect)
            } else if (node.isJsonObject) {
                val item = node.asJsonObject
                val nested = listOf("payload", "menu", "addresses", "items", "dishes", "dish")
                    .mapNotNull(item::get).filter { it.isJsonArray || it.isJsonObject }
                if (nested.isEmpty()) {
                    val dish = context.deserialize<BuffetDish>(item, BuffetDish::class.java)
                    if (!dish.name.isNullOrBlank()) dishes += dish
                } else nested.forEach(::collect)
            }
        }
        collect(json)
        return BuffetMenu(dishes.distinct())
    }
}

data class MealHistoryPage(
    @SerializedName("orders") val orders: List<MealOrder>?,
    @SerializedName("hasNext") val hasNext: Boolean?,
)

data class MealOrder(
    @SerializedName("orderId") val id: Long?,
    @SerializedName("orderType") val orderType: Int?,
    @SerializedName("createdAt") val createdAt: String?,
    @SerializedName("deliveredAt") val deliveredAt: String?,
    @SerializedName("price") val price: Long?,
    @SerializedName("totalPrice") val totalPrice: Long?,
    @SerializedName("items") val items: List<MealOrderItem>?,
)

data class MealOrderItem(
    @SerializedName("complex") val complex: BuffetDish?,
    @SerializedName("dish") val dish: BuffetDish?,
)

data class CalendarWeek(@SerializedName("response") val events: List<CalendarSlot>?)
data class CalendarSlot(
    @SerializedName("start_at") val start: String?,
    @SerializedName("source") val source: String?,
    @SerializedName("finish_at") val finish: String? = null,
    @SerializedName("subject_name") val subject: String? = null,
    @SerializedName("cancelled") val cancelled: Boolean? = null,
)

data class MealClientId(@SerializedName("personId") val person: String)
