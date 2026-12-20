package com.example.model

enum class GameState {
    LIVE,
    UPCOMING,
    FINAL,
}

enum class ScoreboardFilter {
    ALL,
    LIVE,
    TOP_25,
    FOLLOWING,
}

data class TeamBrief(
    val id: String,
    val sport: CollegeSport,
    val displayName: String,
    val shortDisplayName: String,
    val location: String,
    val nickname: String,
    val abbreviation: String,
    val logoUrl: String?,
    val colorHex: String?,
    val alternateColorHex: String?,
) {
    val favoriteKey: String
        get() = sport.favoriteKey(id)
}

data class Competitor(
    val team: TeamBrief,
    val isHome: Boolean,
    val score: String?,
    val rank: Int?,
    val record: String?,
    val isWinner: Boolean,
    val linescores: List<String>,
)

data class Game(
    val id: String,
    val sport: CollegeSport,
    val name: String,
    val shortName: String,
    val dateIso: String,
    val state: GameState,
    val statusDetail: String,
    val statusShort: String,
    val clock: String?,
    val period: Int,
    val away: Competitor,
    val home: Competitor,
    val venue: String?,
    val venueLocation: String?,
    val broadcast: String?,
    val headline: String?,
    val neutralSite: Boolean,
    val isConference: Boolean,
    val situationText: String?,
    val possessionTeamId: String?,
) {
    val isTop25Matchup: Boolean
        get() = away.rank != null || home.rank != null
}

data class ScheduleGame(
    val eventId: String,
    val sport: CollegeSport,
    val dateIso: String,
    val isHome: Boolean,
    val neutralSite: Boolean,
    val opponent: TeamBrief,
    val opponentRank: Int?,
    val teamScore: String?,
    val opponentScore: String?,
    val isWin: Boolean?,
    val state: GameState,
    val statusShort: String,
    val broadcast: String?,
    val venue: String?,
    val headline: String?,
)

data class TeamScheduleDetail(
    val team: TeamBrief,
    val recordSummary: String?,
    val standingSummary: String?,
    val seasonDisplayName: String?,
    val games: List<ScheduleGame>,
)

data class StatComparison(
    val label: String,
    val awayValue: String,
    val homeValue: String,
)

data class PlayerLeader(
    val category: String,
    val athleteName: String,
    val position: String?,
    val headshotUrl: String?,
    val statLine: String,
    val teamAbbreviation: String,
    val isHome: Boolean,
)

data class GameDetail(
    val game: Game,
    val stats: List<StatComparison>,
    val leaders: List<PlayerLeader>,
    val attendance: Int?,
)
