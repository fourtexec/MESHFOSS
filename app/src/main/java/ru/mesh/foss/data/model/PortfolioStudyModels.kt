package ru.mesh.foss.data.model

import com.google.gson.annotations.SerializedName

data class OlympiadResultDTO(
    @SerializedName("contestScoreId") val contestScoreId: Long? = null,
    @SerializedName("olympiadTypeCode") val olympiadTypeCode: Int? = null,
    @SerializedName("nameContest") val nameContest: String? = null,
    @SerializedName("contestScore") val contestScore: Double? = null,
    @SerializedName("maxContestScore") val maxContestScore: Double? = null
)

data class PortfolioFileRefDTO(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String = "",
    @SerializedName("deleted") val deleted: Boolean? = null
)

data class PortfolioNamedItemDTO(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("code") val code: Int? = null,
    @SerializedName("value") val value: String? = null
)

data class PortfolioItemDetailResponse(
    @SerializedName("result") val result: String? = null,
    @SerializedName("data") val data: PortfolioItemDetailDTO? = null
)

data class PortfolioItemDetailDTO(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String? = null,
    @SerializedName("entityType") val entityType: String? = null,
    @SerializedName("entityName") val entityName: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("startDate") val startDate: String? = null,
    @SerializedName("endDate") val endDate: String? = null,
    @SerializedName("creationDate") val creationDate: String? = null,
    @SerializedName("editDate") val editDate: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("rewardNumber") val rewardNumber: String? = null,
    @SerializedName("organizators") val organizators: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("eventNumber") val eventNumber: String? = null,
    @SerializedName("stageEvent") val stageEvent: String? = null,
    @SerializedName("stageStartDate") val stageStartDate: String? = null,
    @SerializedName("stageEndDate") val stageEndDate: String? = null,
    @SerializedName("actionStage") val actionStage: String? = null,
    @SerializedName("actionDate") val actionDate: String? = null,
    @SerializedName("participantNumber") val participantNumber: String? = null,
    @SerializedName("subcategory") val subcategory: String? = null,
    @SerializedName("level") val level: String? = null,
    @SerializedName("levelOlympiad") val levelOlympiad: String? = null,
    @SerializedName("disciplines") val disciplines: String? = null,
    @SerializedName("format") val format: String? = null,
    @SerializedName("profile") val profile: String? = null,
    @SerializedName("result") val result: String? = null,
    @SerializedName("maxScore") val maxScore: Double? = null,
    @SerializedName("source") val source: PortfolioNamedItemDTO? = null,
    @SerializedName("olympiadResult") val olympiadResult: List<OlympiadResultDTO>? = null,
    @SerializedName("fileReferences") val fileReferences: List<PortfolioFileRefDTO>? = null
)

data class PortfolioDiagnosticRatingResponse(
    @SerializedName("result") val result: String? = null,
    @SerializedName("data") val data: List<PortfolioDiagnosticYearDTO>? = null
)

data class PortfolioDiagnosticYearDTO(
    @SerializedName("learningYear") val learningYear: String? = null,
    @SerializedName("independentDiagnosticRating") val independentDiagnosticRating: List<IndependentDiagnosticRatingDTO>? = null
)

data class IndependentDiagnosticRatingDTO(
    @SerializedName("workId") val workId: Long? = null,
    @SerializedName("subject") val subject: String? = null,
    @SerializedName("maxResult") val maxResult: Double? = null,
    @SerializedName("ratingRegion") val ratingRegion: DiagnosticRatingScopeDTO? = null,
    @SerializedName("ratingSchool") val ratingSchool: DiagnosticRatingScopeDTO? = null,
    @SerializedName("ratingClass") val ratingClass: DiagnosticRatingScopeDTO? = null
)

data class DiagnosticRatingScopeDTO(
    @SerializedName("studentPlace") val studentPlace: Int? = null,
    @SerializedName("studentResultMarkValue") val studentResultMarkValue: Int? = null,
    @SerializedName("studentResult") val studentResult: Double? = null,
    @SerializedName("studentLevel") val studentLevel: String? = null,
    @SerializedName("diagnosticMaxResult") val diagnosticMaxResult: String? = null,
    @SerializedName("diagnosticPercentLowerOthers") val diagnosticPercentLowerOthers: Double? = null,
    @SerializedName("firstPlaceResult") val firstPlaceResult: Double? = null,
    @SerializedName("firstDiagnosticExecutionResultMarkValue") val firstPlaceMarkValue: Int? = null
)

data class ProfileAvatar(
    @SerializedName("id") val id: Long?,
    @SerializedName("url") val url: String?,
    @SerializedName("default") val isDefault: Boolean?,
)
