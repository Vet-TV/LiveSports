package com.example.data.network

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface EspnApiService {
    @GET("{sport}/{league}/scoreboard")
    suspend fun getScoreboard(
        @Path("sport") sport: String,
        @Path("league") league: String,
        @Query("dates") dates: String? = null,
        @Query("groups") groups: String? = null,
        @Query("limit") limit: Int = 100,
    ): ResponseBody

    @GET("{sport}/{league}/teams")
    suspend fun getTeams(
        @Path("sport") sport: String,
        @Path("league") league: String,
        @Query("limit") limit: Int = 400,
    ): ResponseBody

    @GET("{sport}/{league}/teams/{teamId}/schedule")
    suspend fun getTeamSchedule(
        @Path("sport") sport: String,
        @Path("league") league: String,
        @Path("teamId") teamId: String,
    ): ResponseBody

    @GET("{sport}/{league}/summary")
    suspend fun getGameSummary(
        @Path("sport") sport: String,
        @Path("league") league: String,
        @Query("event") eventId: String,
    ): ResponseBody
}
