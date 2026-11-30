package ru.mesh.foss.data.api

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.Path
import ru.mesh.foss.data.model.CdzMediaMetadata
import ru.mesh.foss.data.model.CdzStoredResult

internal interface CdzReadApi {
    @GET("cms/api/v5/materials/{id}")
    suspend fun media(@Path("id") id: String, @HeaderMap headers: Map<String, String>): Response<CdzMediaMetadata>

    @GET("webtests/exam/rest/secure/challenge/{challenge}/attempt/{attempt}/result")
    suspend fun result(@Path("challenge") challenge: String, @Path("attempt") attempt: Long,
                       @HeaderMap headers: Map<String, String>): CdzStoredResult
}
