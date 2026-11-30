package ru.mesh.foss.data.api

import retrofit2.Call
import retrofit2.http.*
import ru.mesh.foss.data.model.*

private const val STARS = "api/gamification/v1/"

interface StarApiService {
    @GET(STARS + "profiles")
    fun stars(@Query("personId") person: String, @HeaderMap h: Map<String, String>): Call<StarProfile>

    @POST(STARS + "persons/search")
    fun starPeople(@Body query: StarPeopleQuery, @HeaderMap h: Map<String, String>): Call<List<StarPerson>>

    @GET(STARS + "persons")
    fun starPerson(@Query("gamificationId") code: String, @HeaderMap h: Map<String, String>): Call<StarPerson>

    @POST(STARS + "classes/search")
    fun starClasses(@Body query: StarClassQuery, @HeaderMap h: Map<String, String>): Call<List<StarClass>>

    @POST(STARS + "persons/rating")
    fun starRating(@Body query: StarPeopleQuery, @HeaderMap h: Map<String, String>): Call<StarRows<StarRank>>

    @POST(STARS + "profiles/{profile}/works/search")
    fun starWorks(@Path("profile") profile: Long, @Body query: StarWorkQuery, @HeaderMap h: Map<String, String>): Call<StarRows<StarWork>>

    @GET(STARS + "profiles/{profile}/works/{work}")
    fun starWork(@Path("profile") profile: Long, @Path("work") work: String, @HeaderMap h: Map<String, String>): Call<StarWork>

    @PATCH(STARS + "profiles/{profile}/works/{work}/points")
    fun claimWork(@Path("profile") profile: Long, @Path("work") work: String, @HeaderMap h: Map<String, String>): Call<Unit>

    @POST(STARS + "rewards/system_gift")
    fun claimDaily(@HeaderMap h: Map<String, String>): Call<Unit>

    @POST(STARS + "profiles/{profile}/rewards/{gift}")
    fun sendGift(@Path("profile") profile: Long, @Path("gift") gift: String, @Body body: StarGiftSend, @HeaderMap h: Map<String, String>): Call<Unit>

    @POST(STARS + "profiles/{profile}/rewards")
    fun rewardFeed(@Path("profile") profile: Long, @Query("from") from: String, @Query("to") to: String,
                   @Body query: StarHistoryQuery, @HeaderMap h: Map<String, String>): Call<StarHistory>

    @GET("api/additional_education/v1/ae_groups")
    fun enrolledClubs(@Query("student_id") student: String, @HeaderMap h: Map<String, String>): Call<EnrolledClubs>
}
