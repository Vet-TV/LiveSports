package com.example.data.network

import com.example.model.CollegeSport
import com.example.model.Competitor
import com.example.model.Game
import com.example.model.GameDetail
import com.example.model.GameState
import com.example.model.PlayerLeader
import com.example.model.ScheduleGame
import com.example.model.StatComparison
import com.example.model.TeamBrief
import com.example.model.TeamScheduleDetail
import org.json.JSONArray
import org.json.JSONObject

object EspnJsonParser {

    fun parseScoreboard(json: String, sport: CollegeSport): List<Game> {
        val root = JSONObject(json)
        val events = root.optJSONArray("events") ?: return emptyList()
        val games = mutableListOf<Game>()
        for (i in 0 until events.length()) {
            val eventObj = events.optJSONObject(i) ?: continue
            parseEventToGame(eventObj, sport)?.let { games.add(it) }
        }
        return games.sortedWith(
            compareBy<Game>(
                {
                    when (it.state) {
                        GameState.LIVE -> 0
                        GameState.UPCOMING -> 1
                        GameState.FINAL -> 2
                    }
                },
                { if (it.isTop25Matchup) 0 else 1 },
                { it.dateIso },
            )
        )
    }

    fun parseTeams(json: String, sport: CollegeSport): List<TeamBrief> {
        val root = JSONObject(json)
        val sportsArray = root.optJSONArray("sports") ?: return emptyList()
        val result = mutableListOf<TeamBrief>()
        for (s in 0 until sportsArray.length()) {
            val leagues = sportsArray.optJSONObject(s)?.optJSONArray("leagues") ?: continue
            for (l in 0 until leagues.length()) {
                val teams = leagues.optJSONObject(l)?.optJSONArray("teams") ?: continue
                for (t in 0 until teams.length()) {
                    val wrapper = teams.optJSONObject(t) ?: continue
                    val teamObj = wrapper.optJSONObject("team") ?: wrapper
                    parseTeamBrief(teamObj, sport)?.let { result.add(it) }
                }
            }
        }
        return result.distinctBy { it.id }.sortedBy { it.displayName }
    }

    fun parseTeamSchedule(json: String, sport: CollegeSport, fallbackTeam: TeamBrief?): TeamScheduleDetail? {
        val root = JSONObject(json)
        val teamObj = root.optJSONObject("team")
        val team = if (teamObj != null) {
            parseTeamBrief(teamObj, sport) ?: fallbackTeam
        } else {
            fallbackTeam
        } ?: return null

        val recordSummary = teamObj?.optString("recordSummary")?.takeIf { it.isNotBlank() }
        val standingSummary = teamObj?.optString("standingSummary")?.takeIf { it.isNotBlank() }
        val seasonDisplayName = root.optJSONObject("season")?.optString("displayName")?.takeIf { it.isNotBlank() }

        val events = root.optJSONArray("events") ?: JSONArray()
        val scheduleGames = mutableListOf<ScheduleGame>()
        for (i in 0 until events.length()) {
            val event = events.optJSONObject(i) ?: continue
            val eventId = event.optString("id").takeIf { it.isNotBlank() } ?: continue
            val dateIso = event.optString("date")
            val comp = event.optJSONArray("competitions")?.optJSONObject(0) ?: continue
            val competitors = comp.optJSONArray("competitors") ?: continue
            if (competitors.length() < 2) continue

            var myComp: JSONObject? = null
            var oppComp: JSONObject? = null
            for (c in 0 until competitors.length()) {
                val item = competitors.optJSONObject(c) ?: continue
                val cId = item.optString("id").ifBlank { item.optJSONObject("team")?.optString("id").orEmpty() }
                if (cId == team.id) {
                    myComp = item
                } else {
                    oppComp = item
                }
            }
            if (myComp == null || oppComp == null) {
                myComp = competitors.optJSONObject(0)
                oppComp = competitors.optJSONObject(1)
            }
            val oppTeamObj = oppComp?.optJSONObject("team") ?: continue
            val opponent = parseTeamBrief(oppTeamObj, sport) ?: continue
            val statusObj = comp.optJSONObject("status") ?: event.optJSONObject("status")
            val state = parseGameState(statusObj)
            val statusType = statusObj?.optJSONObject("type")
            val statusShort = statusType?.optString("shortDetail")
                ?.takeIf { it.isNotBlank() }
                ?: statusType?.optString("description")
                ?: ""

            val myScore = extractScoreString(myComp?.opt("score"))
            val oppScore = extractScoreString(oppComp.opt("score"))
            val isHome = myComp?.optString("homeAway") == "home"
            val neutralSite = comp.optBoolean("neutralSite", false)
            val isWin = if (state == GameState.FINAL) {
                when {
                    myComp?.has("winner") == true -> myComp.optBoolean("winner")
                    myScore != null && oppScore != null -> {
                        val ms = myScore.toIntOrNull()
                        val os = oppScore.toIntOrNull()
                        if (ms != null && os != null) ms > os else null
                    }
                    else -> null
                }
            } else {
                null
            }

            val oppRank = extractRank(oppComp)
            val broadcast = extractBroadcast(comp)
            val venue = comp.optJSONObject("venue")?.optString("fullName")?.takeIf { it.isNotBlank() }
            val headline = extractHeadline(comp)

            scheduleGames.add(
                ScheduleGame(
                    eventId = eventId,
                    sport = sport,
                    dateIso = dateIso,
                    isHome = isHome,
                    neutralSite = neutralSite,
                    opponent = opponent,
                    opponentRank = oppRank,
                    teamScore = myScore,
                    opponentScore = oppScore,
                    isWin = isWin,
                    state = state,
                    statusShort = statusShort,
                    broadcast = broadcast,
                    venue = venue,
                    headline = headline,
                )
            )
        }

        return TeamScheduleDetail(
            team = team,
            recordSummary = recordSummary,
            standingSummary = standingSummary,
            seasonDisplayName = seasonDisplayName,
            games = scheduleGames,
        )
    }

    fun parseGameSummary(json: String, sport: CollegeSport, fallbackGame: Game?): GameDetail? {
        val root = JSONObject(json)
        val header = root.optJSONObject("header")
        val headerComp = header?.optJSONArray("competitions")?.optJSONObject(0)
        val gameInfo = root.optJSONObject("gameInfo")
        val parsedGame = if (header != null && headerComp != null) {
            parseHeaderCompetitionToGame(header, headerComp, gameInfo, sport, fallbackGame)
        } else {
            fallbackGame
        } ?: return null

        val attendance = gameInfo?.optInt("attendance", -1)?.takeIf { it > 0 }

        val stats = parseTeamStats(root, parsedGame.away.team.id, parsedGame.home.team.id)
        val leaders = parseLeaders(root, parsedGame.away.team.id, parsedGame.home.team.id)

        return GameDetail(
            game = parsedGame,
            stats = stats,
            leaders = leaders,
            attendance = attendance,
        )
    }

    private fun parseEventToGame(eventObj: JSONObject, sport: CollegeSport): Game? {
        val id = eventObj.optString("id").takeIf { it.isNotBlank() } ?: return null
        val comp = eventObj.optJSONArray("competitions")?.optJSONObject(0) ?: return null
        val competitors = comp.optJSONArray("competitors") ?: return null

        var home: Competitor? = null
        var away: Competitor? = null
        for (i in 0 until competitors.length()) {
            val cObj = competitors.optJSONObject(i) ?: continue
            val parsed = parseCompetitor(cObj, sport) ?: continue
            if (parsed.isHome) home = parsed else away = parsed
        }
        val finalAway = away ?: return null
        val finalHome = home ?: return null

        val statusObj = comp.optJSONObject("status") ?: eventObj.optJSONObject("status")
        val statusType = statusObj?.optJSONObject("type")
        val state = parseGameState(statusObj)
        val statusDetail = statusType?.optString("detail").orEmpty()
        val statusShort = statusType?.optString("shortDetail")
            ?.takeIf { it.isNotBlank() }
            ?: statusDetail
        val clock = statusObj?.optString("displayClock")?.takeIf { it.isNotBlank() }
        val period = statusObj?.optInt("period", 0) ?: 0

        val venueObj = comp.optJSONObject("venue")
        val venue = venueObj?.optString("fullName")?.takeIf { it.isNotBlank() }
        val address = venueObj?.optJSONObject("address")
        val venueLocation = listOfNotNull(
            address?.optString("city")?.takeIf { it.isNotBlank() },
            address?.optString("state")?.takeIf { it.isNotBlank() },
        ).joinToString(", ").takeIf { it.isNotBlank() }

        val situation = comp.optJSONObject("situation")
        val situationText = situation?.optString("downDistanceText")?.takeIf { it.isNotBlank() }
            ?: situation?.optString("shortDownDistanceText")?.takeIf { it.isNotBlank() }
            ?: situation?.optJSONObject("lastPlay")?.optString("text")?.takeIf { it.isNotBlank() && state == GameState.LIVE }
        val possessionId = situation?.optString("possession")?.takeIf { it.isNotBlank() }

        return Game(
            id = id,
            sport = sport,
            name = eventObj.optString("name"),
            shortName = eventObj.optString("shortName"),
            dateIso = comp.optString("date").ifBlank { eventObj.optString("date") },
            state = state,
            statusDetail = statusDetail,
            statusShort = statusShort,
            clock = clock,
            period = period,
            away = finalAway,
            home = finalHome,
            venue = venue,
            venueLocation = venueLocation,
            broadcast = extractBroadcast(comp),
            headline = extractHeadline(comp),
            neutralSite = comp.optBoolean("neutralSite", false),
            isConference = comp.optBoolean("conferenceCompetition", false),
            situationText = situationText,
            possessionTeamId = possessionId,
        )
    }

    private fun parseHeaderCompetitionToGame(
        header: JSONObject,
        comp: JSONObject,
        gameInfo: JSONObject?,
        sport: CollegeSport,
        fallback: Game?,
    ): Game? {
        val id = header.optString("id").ifBlank { fallback?.id.orEmpty() }
        if (id.isBlank()) return null

        val competitors = comp.optJSONArray("competitors") ?: return fallback
        var home: Competitor? = null
        var away: Competitor? = null
        for (i in 0 until competitors.length()) {
            val cObj = competitors.optJSONObject(i) ?: continue
            val parsed = parseCompetitor(cObj, sport) ?: continue
            if (parsed.isHome) home = parsed else away = parsed
        }
        val finalAway = away ?: fallback?.away ?: return null
        val finalHome = home ?: fallback?.home ?: return null

        val statusObj = comp.optJSONObject("status")
        val statusType = statusObj?.optJSONObject("type")
        val state = parseGameState(statusObj)
        val statusDetail = statusType?.optString("detail")?.takeIf { it.isNotBlank() }
            ?: fallback?.statusDetail.orEmpty()
        val statusShort = statusType?.optString("shortDetail")?.takeIf { it.isNotBlank() }
            ?: statusDetail
        val clock = statusObj?.optString("displayClock")?.takeIf { it.isNotBlank() }
        val period = statusObj?.optInt("period", 0) ?: fallback?.period ?: 0

        val venueObj = gameInfo?.optJSONObject("venue")
        val venue = venueObj?.optString("fullName")?.takeIf { it.isNotBlank() } ?: fallback?.venue
        val address = venueObj?.optJSONObject("address")
        val venueLocation = listOfNotNull(
            address?.optString("city")?.takeIf { it.isNotBlank() },
            address?.optString("state")?.takeIf { it.isNotBlank() },
        ).joinToString(", ").takeIf { it.isNotBlank() } ?: fallback?.venueLocation

        val broadcast = extractBroadcast(comp) ?: fallback?.broadcast
        val headline = header.optJSONArray("gameNote")?.optString(0)?.takeIf { it.isNotBlank() }
            ?: header.optString("gameNote").takeIf { it.isNotBlank() }
            ?: extractHeadline(comp)
            ?: fallback?.headline

        return Game(
            id = id,
            sport = sport,
            name = "${finalAway.team.displayName} at ${finalHome.team.displayName}",
            shortName = "${finalAway.team.abbreviation} @ ${finalHome.team.abbreviation}",
            dateIso = comp.optString("date").ifBlank { fallback?.dateIso.orEmpty() },
            state = state,
            statusDetail = statusDetail,
            statusShort = statusShort,
            clock = clock,
            period = period,
            away = finalAway,
            home = finalHome,
            venue = venue,
            venueLocation = venueLocation,
            broadcast = broadcast,
            headline = headline,
            neutralSite = comp.optBoolean("neutralSite", fallback?.neutralSite ?: false),
            isConference = comp.optBoolean("conferenceCompetition", fallback?.isConference ?: false),
            situationText = fallback?.situationText,
            possessionTeamId = fallback?.possessionTeamId,
        )
    }

    private fun parseCompetitor(obj: JSONObject, sport: CollegeSport): Competitor? {
        val teamObj = obj.optJSONObject("team") ?: return null
        val team = parseTeamBrief(teamObj, sport) ?: return null
        val isHome = obj.optString("homeAway") == "home"
        val score = extractScoreString(obj.opt("score"))
        val rank = extractRank(obj)
        val isWinner = obj.optBoolean("winner", false)

        val recordsArr = obj.optJSONArray("records") ?: obj.optJSONArray("record")
        var record: String? = null
        if (recordsArr != null && recordsArr.length() > 0) {
            for (r in 0 until recordsArr.length()) {
                val rec = recordsArr.optJSONObject(r) ?: continue
                val type = rec.optString("type")
                val summary = rec.optString("summary").ifBlank { rec.optString("displayValue") }
                if (type == "total" && summary.isNotBlank()) {
                    record = summary
                    break
                }
                if (record == null && summary.isNotBlank()) {
                    record = summary
                }
            }
        }

        val linescoresArr = obj.optJSONArray("linescores")
        val linescores = mutableListOf<String>()
        if (linescoresArr != null) {
            for (i in 0 until linescoresArr.length()) {
                val ls = linescoresArr.optJSONObject(i) ?: continue
                val display = ls.optString("displayValue").takeIf { it.isNotBlank() }
                    ?: ls.optDouble("value", Double.NaN).takeIf { !it.isNaN() }?.toInt()?.toString()
                if (display != null) linescores.add(display)
            }
        }

        return Competitor(
            team = team,
            isHome = isHome,
            score = score,
            rank = rank,
            record = record,
            isWinner = isWinner,
            linescores = linescores,
        )
    }

    private fun parseTeamBrief(obj: JSONObject, sport: CollegeSport): TeamBrief? {
        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
        val location = obj.optString("location").takeIf { it.isNotBlank() } ?: ""
        val nickname = obj.optString("name").takeIf { it.isNotBlank() }
            ?: obj.optString("nickname").takeIf { it.isNotBlank() }
            ?: ""
        val displayName = obj.optString("displayName").takeIf { it.isNotBlank() }
            ?: "$location $nickname".trim().ifBlank { "Team $id" }
        val shortDisplayName = obj.optString("shortDisplayName").takeIf { it.isNotBlank() }
            ?: location.ifBlank { displayName }
        val abbreviation = obj.optString("abbreviation").takeIf { it.isNotBlank() }
            ?: shortDisplayName.take(4).uppercase()
        val logoUrl = extractLogoUrl(obj)
        val colorHex = obj.optString("color").takeIf { it.length == 6 }
        val altColorHex = obj.optString("alternateColor").takeIf { it.length == 6 }

        return TeamBrief(
            id = id,
            sport = sport,
            displayName = displayName,
            shortDisplayName = shortDisplayName,
            location = location,
            nickname = nickname,
            abbreviation = abbreviation,
            logoUrl = logoUrl,
            colorHex = colorHex,
            alternateColorHex = altColorHex,
        )
    }

    private fun parseTeamStats(root: JSONObject, awayId: String, homeId: String): List<StatComparison> {
        val boxscore = root.optJSONObject("boxscore") ?: return emptyList()
        val teams = boxscore.optJSONArray("teams") ?: return emptyList()
        if (teams.length() < 2) return emptyList()

        val awayStats = linkedMapOf<String, String>()
        val homeStats = linkedMapOf<String, String>()
        val labels = linkedMapOf<String, String>()

        for (i in 0 until teams.length()) {
            val teamEntry = teams.optJSONObject(i) ?: continue
            val tId = teamEntry.optJSONObject("team")?.optString("id") ?: continue
            val statsArr = teamEntry.optJSONArray("statistics") ?: continue
            val targetMap = when (tId) {
                awayId -> awayStats
                homeId -> homeStats
                else -> if (i == 0) awayStats else homeStats
            }
            for (s in 0 until statsArr.length()) {
                val stat = statsArr.optJSONObject(s) ?: continue
                val key = stat.optString("name").ifBlank { stat.optString("label") }
                val label = stat.optString("label").ifBlank { key }
                val value = stat.optString("displayValue")
                if (key.isNotBlank() && value.isNotBlank()) {
                    labels[key] = label
                    targetMap[key] = value
                }
            }
        }

        return labels.entries.mapNotNull { (key, label) ->
            val aVal = awayStats[key] ?: return@mapNotNull null
            val hVal = homeStats[key] ?: return@mapNotNull null
            StatComparison(label = label, awayValue = aVal, homeValue = hVal)
        }.take(10)
    }

    private fun parseLeaders(root: JSONObject, awayId: String, homeId: String): List<PlayerLeader> {
        val leadersArr = root.optJSONArray("leaders") ?: return emptyList()
        val result = mutableListOf<PlayerLeader>()
        for (t in 0 until leadersArr.length()) {
            val teamLeaderObj = leadersArr.optJSONObject(t) ?: continue
            val teamObj = teamLeaderObj.optJSONObject("team")
            val tId = teamObj?.optString("id") ?: ""
            val abbr = teamObj?.optString("abbreviation").orEmpty()
            val isHome = tId == homeId || (tId != awayId && t == 1)
            val categories = teamLeaderObj.optJSONArray("leaders") ?: continue
            for (c in 0 until categories.length()) {
                val catObj = categories.optJSONObject(c) ?: continue
                val catLabel = catObj.optString("displayName").ifBlank { catObj.optString("shortDisplayName") }
                val topAthleteEntry = catObj.optJSONArray("leaders")?.optJSONObject(0) ?: continue
                val athlete = topAthleteEntry.optJSONObject("athlete") ?: continue
                val athleteName = athlete.optString("shortName").ifBlank { athlete.optString("displayName") }
                val position = athlete.optJSONObject("position")?.optString("abbreviation")?.takeIf { it.isNotBlank() }
                val headshot = athlete.optJSONObject("headshot")?.optString("href")?.takeIf { it.isNotBlank() }
                val statLine = topAthleteEntry.optString("displayValue")
                if (athleteName.isNotBlank() && statLine.isNotBlank()) {
                    result.add(
                        PlayerLeader(
                            category = catLabel,
                            athleteName = athleteName,
                            position = position,
                            headshotUrl = headshot,
                            statLine = statLine,
                            teamAbbreviation = abbr,
                            isHome = isHome,
                        )
                    )
                }
            }
        }
        return result.take(6)
    }

    private fun extractLogoUrl(teamObj: JSONObject): String? {
        val direct = teamObj.optString("logo").takeIf { it.isNotBlank() }
        if (direct != null) return direct
        val logos = teamObj.optJSONArray("logos") ?: return null
        for (i in 0 until logos.length()) {
            val href = logos.optJSONObject(i)?.optString("href")?.takeIf { it.isNotBlank() }
            if (href != null) return href
        }
        return null
    }

    private fun extractScoreString(raw: Any?): String? = when (raw) {
        is String -> raw.takeIf { it.isNotBlank() }
        is Number -> raw.toInt().toString()
        is JSONObject -> raw.optString("displayValue").takeIf { it.isNotBlank() }
            ?: raw.optDouble("value", Double.NaN).takeIf { !it.isNaN() }?.toInt()?.toString()
        else -> null
    }

    private fun extractRank(compObj: JSONObject): Int? {
        val curated = compObj.optJSONObject("curatedRank")?.optInt("current", 99)
        if (curated != null && curated in 1..25) return curated
        val direct = compObj.optInt("rank", 99)
        return direct.takeIf { it in 1..25 }
    }

    private fun extractBroadcast(compObj: JSONObject): String? {
        val broadcasts = compObj.optJSONArray("broadcasts")
        if (broadcasts != null) {
            for (i in 0 until broadcasts.length()) {
                val b = broadcasts.optJSONObject(i) ?: continue
                val names = b.optJSONArray("names")
                if (names != null && names.length() > 0) {
                    val name = names.optString(0).takeIf { it.isNotBlank() }
                    if (name != null) return name
                }
                val media = b.optJSONObject("media")?.optString("shortName")?.takeIf { it.isNotBlank() }
                if (media != null) return media
            }
        }
        val geo = compObj.optJSONArray("geoBroadcasts")
        if (geo != null) {
            for (i in 0 until geo.length()) {
                val media = geo.optJSONObject(i)?.optJSONObject("media")?.optString("shortName")?.takeIf { it.isNotBlank() }
                if (media != null) return media
            }
        }
        return null
    }

    private fun extractHeadline(compObj: JSONObject): String? {
        val notes = compObj.optJSONArray("notes") ?: return null
        for (i in 0 until notes.length()) {
            val headline = notes.optJSONObject(i)?.optString("headline")?.takeIf { it.isNotBlank() }
            if (headline != null) return headline
        }
        return null
    }

    private fun parseGameState(statusObj: JSONObject?): GameState {
        val stateStr = statusObj?.optJSONObject("type")?.optString("state")?.lowercase()
        val completed = statusObj?.optJSONObject("type")?.optBoolean("completed", false) ?: false
        return when {
            stateStr == "in" -> GameState.LIVE
            stateStr == "post" || completed -> GameState.FINAL
            else -> GameState.UPCOMING
        }
    }
}
