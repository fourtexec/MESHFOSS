package ru.mesh.foss.data.model

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonParseException
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import java.lang.reflect.Type

@JsonAdapter(DiaryFeedAdapter::class)
data class DiaryFeed(@SerializedName("items") val items: List<DiaryEvent>)

/** The mobile API returns either an array or a paged object. */
class DiaryFeedAdapter : JsonDeserializer<DiaryFeed> {
    override fun deserialize(json: JsonElement, type: Type, context: JsonDeserializationContext): DiaryFeed {
        val rows = if (json.isJsonObject) json.asJsonObject.run { get("payload") ?: get("items") } else json
        if (rows?.isJsonArray != true) throw JsonParseException("Invalid diary feed")
        return DiaryFeed(rows.asJsonArray.filter { it.isJsonObject }.map { context.deserialize(it, DiaryEvent::class.java) })
    }
}

data class DiaryEvent(
    @SerializedName("event_type") val type: String?,
    @SerializedName(value = "datetime", alternate = ["created_at"]) val date: String?,
    @SerializedName("subject_name") val subject: String?,
    @SerializedName("old_mark_value") val oldMark: String?,
    @SerializedName("new_mark_value") val newMark: String?,
    @SerializedName("new_hw_description") val homework: String?,
    @SerializedName("new_mark_comment") val markComment: String?,
    @SerializedName("new_lesson_comment") val lessonComment: String?,
    @SerializedName("control_form_name") val form: String?,
    @SerializedName(value = "id", alternate = ["event_id"]) val id: String? = null,
    @SerializedName("new_mark_is_point") val point: Boolean? = null,
)

data class SchoolPeriods(@SerializedName("periods") val periods: List<SchoolPeriod>?)
data class SchoolPeriod(
    @SerializedName("name") val name: String?,
    @SerializedName("begin_date") val begin: String?,
    @SerializedName("end_date") val end: String?,
    @SerializedName("is_vacation") val vacation: Boolean?,
)

data class MedicalRecord(
    @SerializedName("type") val type: String?,
    @SerializedName("date") val date: String?,
    @SerializedName("student_profile_id") val studentId: String?,
)

data class ExamResults(@SerializedName("data") val exams: List<StateExam>?)
data class StateExam(
    @SerializedName("name") val subject: String?,
    @SerializedName("date") val date: String?,
    @SerializedName("formaGia") val form: String?,
    @SerializedName("normalizedMarkValue") val grade: String?,
    @SerializedName("primaryMarkValue") val score: Int?,
    @SerializedName("normalizedMarkBasis") val gradeBasis: String? = null,
    @SerializedName("primaryMarkBasis") val scoreBasis: Int? = null,
    @SerializedName("positiveResultThreshold") val threshold: Int? = null,
    @SerializedName("percentMarkValue") val percent: Int? = null,
    @SerializedName("approbation") val trial: Boolean? = null,
    @SerializedName("isCredit") val credit: Int? = null,
    @SerializedName("examResult") val details: StateExamDetail? = null,
)

data class StateExamDetail(
    @SerializedName("variant") val variant: Int?,
    @SerializedName("scoreA") val scoreA: Int?,
    @SerializedName("scoreB") val scoreB: Int?,
    @SerializedName("scoreC") val scoreC: Int?,
    @SerializedName("scoreD") val scoreD: Int?,
    @SerializedName("url") val url: String?,
)

data class ClubQuery(
    @SerializedName("searchString") val query: String?,
    @SerializedName("searchResultLimit") val range: ClubRange = ClubRange(),
    @SerializedName("isOpen") val open: Boolean? = null,
    @SerializedName("excludeScheduleSlots") val excludeSlots: Boolean = false,
)
data class ClubRange(@SerializedName("minValue") val from: Int = 1, @SerializedName("maxValue") val to: Int = 25)
data class ClubResults(@SerializedName("searchResItems") val clubs: List<SchoolClub>?)
data class CircleAgeRange(
    @SerializedName("minValue") val minValue: Int? = null,
    @SerializedName("maxValue") val maxValue: Int? = null
)

data class CircleResourceContact(
    @SerializedName("name") val name: String? = null,
    @SerializedName("position") val position: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("email") val email: String? = null
)

data class CircleOrganization(
    @SerializedName("name") val name: String? = null,
    @SerializedName("inn") val inn: String? = null
)

data class CircleAddress(
    @SerializedName("fullAddress") val fullAddress: String? = null
)

data class CirclePlaceService(
    @SerializedName("placeServiceId") val placeServiceId: Long? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("address") val address: CircleAddress? = null
)

data class CircleLearnSchedule(
    @SerializedName("scheduleString") val scheduleString: String? = null
)

data class CircleServiceClass(
    @SerializedName("serviceClassId") val serviceClassId: Long? = null,
    @SerializedName("serviceClassCode") val serviceClassCode: String? = null,
    @SerializedName("serviceClassName") val serviceClassName: String? = null,
    @SerializedName("teacher") val teacher: String? = null,
    @SerializedName("learnSchedule") val learnSchedule: List<CircleLearnSchedule>? = null
)

data class CircleSlot(
    @SerializedName("slotId") val slotId: String? = null,
    @SerializedName("volume") val volume: Int? = null,
    @SerializedName("volumeUsed") val volumeUsed: Int? = null,
    @SerializedName("serviceClass") val serviceClass: CircleServiceClass? = null
)

data class CirclePayment(
    @SerializedName("sumPerPeriod") val sumPerPeriod: Double? = null,
    @SerializedName("sumPerLesson") val sumPerLesson: Double? = null
)

data class CircleDuration(
    @SerializedName("years") val years: Int? = null,
    @SerializedName("months") val months: Int? = null,
    @SerializedName("weeks") val weeks: Int? = null,
    @SerializedName("days") val days: Int? = null
)

data class SchoolClub(
    @SerializedName("programmShortName") val title: String?,
    @SerializedName("classificatorName") val category: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("scheduleOfService") val schedule: String?,
    @SerializedName("financingDescription") val financing: String?,
    @SerializedName("serviceId") val id: Long? = null,
    @SerializedName("isOpen") val open: Boolean? = null,
    @SerializedName("programmService") val program: String? = null,
    @SerializedName("educationType") val type: String? = null,
    @SerializedName("programmLevel") val level: String? = null,
    @SerializedName("typeFinancing") val financingType: Int? = null,
    @SerializedName("availablePlaces") val availablePlaces: Int? = null,
    @SerializedName("ageMale") val ageMale: CircleAgeRange? = null,
    @SerializedName("ageFemale") val ageFemale: CircleAgeRange? = null,
    @SerializedName("organizationResourceType") val contacts: List<CircleResourceContact>? = null,
    @SerializedName("organization") val organization: CircleOrganization? = null,
    @SerializedName("placeService") val placeService: CirclePlaceService? = null,
    @SerializedName("slots") val slots: List<CircleSlot>? = null,
    @SerializedName("payment") val payment: CirclePayment? = null,
    @SerializedName("duration") val duration: CircleDuration? = null,
)

data class GiftQuery(
    @SerializedName("pagination") val pagination: GiftPage = GiftPage(),
    @SerializedName("filters") val filters: GiftFilters = GiftFilters(),
)
data class GiftPage(@SerializedName("pageNumber") val page: Int = 1, @SerializedName("pageSize") val size: Int = 50)
data class GiftFilters(
    @SerializedName("rewardTypes") val types: List<String> = listOf("GIFT"),
    @SerializedName("statuses") val statuses: List<String> = listOf("ACTIVE"),
    @SerializedName("isEmptyHidden") val hideEmpty: Boolean = true,
)
data class GiftResults(@SerializedName("content") val gifts: List<SchoolGift>?)
data class SchoolGift(
    @SerializedName("name") val title: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("points") val cost: Int?,
    @SerializedName("id") val id: String? = null,
    @SerializedName("balance") val stock: Int? = null,
    @SerializedName("imageUrl") val image: String? = null,
    @SerializedName("animationUrl") val animation: String? = null,
)

data class CollegeSchool(
    @SerializedName("name") val name: String?,
    @SerializedName("founder_name") val founder: String?,
)

data class CollegeStudentCard(
    @SerializedName("student_card_number") val number: String?,
    @SerializedName("student_card_issue_date") val issued: String?,
    @SerializedName("student_card_valid_until") val validUntil: String?,
    @SerializedName("profession_specialty_name") val specialty: String?,
    @SerializedName("education_form_name") val educationForm: String?,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("education_level_name") val level: String? = null,
    @SerializedName("class_level_name") val classLevel: String? = null,
    @SerializedName("enrollment_order_number") val enrollmentNumber: String? = null,
    @SerializedName("enrollment_order_date") val enrollmentDate: String? = null,
    @SerializedName("school") val school: CollegeSchool? = null,
)

data class LessonDetails(
    @SerializedName("details") val details: LessonTopic?,
    @SerializedName("marks") val marks: List<LessonGrade>? = null,
    @SerializedName("lesson_homeworks") val homeworks: List<LessonTask>?,
    @SerializedName("building_name") val building: String? = null,
)
data class LessonTopic(
    @SerializedName("lesson_topic") val title: String?,
    @SerializedName("additional_materials") val materials: List<LessonMaterial>?,
)
data class LessonMaterial(@SerializedName("title") val title: String?)
data class LessonTask(
    @SerializedName("homework") val text: String?,
    @SerializedName("additional_materials") val materials: List<LessonMaterial>?,
)


data class LessonGrade(
    @SerializedName("id") val id: String?,
    @SerializedName("value") val text: String?,
    @SerializedName("weight") val weight: Double?,
)
