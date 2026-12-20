package com.example.model

import androidx.annotation.StringRes
import com.example.R

enum class CollegeSport(
    val shortCode: String,
    @StringRes val labelRes: Int,
    val sportPath: String,
    val leaguePath: String,
    val scoreboardGroup: String?,
    val periodPrefix: String,
    val totalRegularPeriods: Int,
) {
    NCAAM(
        shortCode = "NCAAM",
        labelRes = R.string.sport_ncaam,
        sportPath = "basketball",
        leaguePath = "mens-college-basketball",
        scoreboardGroup = "50",
        periodPrefix = "H",
        totalRegularPeriods = 2,
    ),
    NCAAF(
        shortCode = "NCAAF",
        labelRes = R.string.sport_ncaaf,
        sportPath = "football",
        leaguePath = "college-football",
        scoreboardGroup = "80",
        periodPrefix = "Q",
        totalRegularPeriods = 4,
    ),
    NCAAW(
        shortCode = "NCAAW",
        labelRes = R.string.sport_ncaaw,
        sportPath = "basketball",
        leaguePath = "womens-college-basketball",
        scoreboardGroup = "50",
        periodPrefix = "Q",
        totalRegularPeriods = 4,
    ),
    HOCKEY(
        shortCode = "NCAAH",
        labelRes = R.string.sport_hockey,
        sportPath = "hockey",
        leaguePath = "mens-college-hockey",
        scoreboardGroup = null,
        periodPrefix = "P",
        totalRegularPeriods = 3,
    ),
    BASEBALL(
        shortCode = "NCAAB",
        labelRes = R.string.sport_baseball,
        sportPath = "baseball",
        leaguePath = "college-baseball",
        scoreboardGroup = null,
        periodPrefix = "",
        totalRegularPeriods = 9,
    );

    fun favoriteKey(teamId: String): String = "$name:$teamId"

    companion object {
        fun fromNameOrDefault(name: String?): CollegeSport =
            entries.firstOrNull { it.name == name } ?: NCAAM

        fun parseFavoriteKey(key: String): Pair<CollegeSport, String>? {
            val idx = key.indexOf(':')
            if (idx <= 0 || idx >= key.lastIndex) return null
            val sport = entries.firstOrNull { it.name == key.substring(0, idx) } ?: return null
            val teamId = key.substring(idx + 1)
            return sport to teamId
        }
    }
}
