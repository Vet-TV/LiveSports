package com.example.data.repository

import com.example.data.network.EspnApiService
import com.example.data.network.EspnJsonParser
import com.example.data.network.NetworkModule
import com.example.model.CollegeSport
import com.example.model.Game
import com.example.model.GameDetail
import com.example.model.TeamBrief
import com.example.model.TeamScheduleDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

class SportsRepository(
    private val api: EspnApiService = NetworkModule.espnApiService,
) {
    private val teamsCache = ConcurrentHashMap<CollegeSport, List<TeamBrief>>()

    suspend fun fetchScoreboard(sport: CollegeSport, dateQuery: String?): List<Game> =
        withContext(Dispatchers.IO) {
            val body = api.getScoreboard(
                sport = sport.sportPath,
                league = sport.leaguePath,
                dates = dateQuery,
                groups = sport.scoreboardGroup,
                limit = 100,
            )
            val json = body.use { it.string() }
            EspnJsonParser.parseScoreboard(json, sport)
        }

    suspend fun fetchTeams(sport: CollegeSport, forceRefresh: Boolean = false): List<TeamBrief> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                teamsCache[sport]?.let { return@withContext it }
            }
            val body = api.getTeams(
                sport = sport.sportPath,
                league = sport.leaguePath,
                limit = 400,
            )
            val json = body.use { it.string() }
            val parsed = EspnJsonParser.parseTeams(json, sport)
            if (parsed.isNotEmpty()) {
                teamsCache[sport] = parsed
            }
            parsed
        }

    suspend fun fetchTeamSchedule(
        sport: CollegeSport,
        teamId: String,
        fallbackTeam: TeamBrief? = null,
    ): TeamScheduleDetail = withContext(Dispatchers.IO) {
        val body = api.getTeamSchedule(
            sport = sport.sportPath,
            league = sport.leaguePath,
            teamId = teamId,
        )
        val json = body.use { it.string() }
        EspnJsonParser.parseTeamSchedule(json, sport, fallbackTeam)
            ?: throw IllegalStateException("Schedule data unavailable for team $teamId")
    }

    suspend fun fetchGameDetail(
        sport: CollegeSport,
        eventId: String,
        fallbackGame: Game? = null,
    ): GameDetail = withContext(Dispatchers.IO) {
        val body = api.getGameSummary(
            sport = sport.sportPath,
            league = sport.leaguePath,
            eventId = eventId,
        )
        val json = body.use { it.string() }
        EspnJsonParser.parseGameSummary(json, sport, fallbackGame)
            ?: throw IllegalStateException("Game summary unavailable for event $eventId")
    }
}

object SportsDateFormatter {
    private val isoFormats = listOf(
        "yyyy-MM-dd'T'HH:mm'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
    )

    fun dateQueryForOffset(dayOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        return SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.time)
    }

    fun dayChipLabel(dayOffset: Int): Pair<String, String> {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        val dow = when (dayOffset) {
            0 -> "TODAY"
            -1 -> "YEST"
            1 -> "TMRW"
            else -> SimpleDateFormat("EEE", Locale.US).format(cal.time).uppercase()
        }
        val dateStr = SimpleDateFormat("MMM d", Locale.US).format(cal.time)
        return dow to dateStr
    }

    fun fullDateBanner(dayOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        return SimpleDateFormat("EEEE, MMMM d", Locale.US).format(cal.time)
    }

    fun formatGameTime(dateIso: String): String {
        val date = parseIsoDate(dateIso) ?: return ""
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
    }

    fun formatScheduleDate(dateIso: String): String {
        val date = parseIsoDate(dateIso) ?: return ""
        return SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date)
    }

    fun formatScheduleDateTime(dateIso: String): String {
        val date = parseIsoDate(dateIso) ?: return ""
        return SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()).format(date)
    }

    private fun parseIsoDate(raw: String): Date? {
        if (raw.isBlank()) return null
        for (pattern in isoFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(raw)
                if (parsed != null) return parsed
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return null
    }
}
