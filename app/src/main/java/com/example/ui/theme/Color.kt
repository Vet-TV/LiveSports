package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Stadium Night (Dark) palette
val NightBackground = Color(0xFF090D16)
val NightSurface = Color(0xFF0F1623)
val NightSurfaceContainerLow = Color(0xFF111927)
val NightSurfaceContainer = Color(0xFF151F30)
val NightSurfaceContainerHigh = Color(0xFF1D2A40)
val NightOutline = Color(0xFF283652)
val NightOutlineVariant = Color(0xFF1E293B)

val TurfEmerald = Color(0xFF10B981)
val TurfEmeraldDark = Color(0xFF059669)
val TurfEmeraldContainer = Color(0xFF064E3B)
val OnTurfEmerald = Color(0xFF022C22)

val VarsityGold = Color(0xFFF59E0B)
val VarsityGoldDark = Color(0xFFD97706)
val VarsityGoldContainer = Color(0xFF451A03)

val BroadcastCyan = Color(0xFF38BDF8)
val BroadcastCyanDark = Color(0xFF0284C7)

val LiveCrimson = Color(0xFFEF4444)
val LiveCrimsonDark = Color(0xFFDC2626)

val StadiumWhite = Color(0xFFF8FAFC)
val SlateMuted = Color(0xFF94A3B8)

// Campus Daylight (Light) palette
val DayBackground = Color(0xFFF2F5FA)
val DaySurface = Color(0xFFFFFFFF)
val DaySurfaceContainerLow = Color(0xFFF8FAFC)
val DaySurfaceContainer = Color(0xFFFFFFFF)
val DaySurfaceContainerHigh = Color(0xFFE8EEF6)
val DayOutline = Color(0xFFCBD5E1)
val DayOutlineVariant = Color(0xFFE2E8F0)
val DayInk = Color(0xFF0F172A)
val DayMuted = Color(0xFF475569)

@Immutable
data class VarsityExtendedColors(
    val liveAccent: Color,
    val liveSurface: Color,
    val rankGold: Color,
    val rankSurface: Color,
    val winBadge: Color,
    val winSurface: Color,
    val lossBadge: Color,
    val lossSurface: Color,
    val broadcastAccent: Color,
    val broadcastSurface: Color,
    val cardBorder: Color,
    val mutedScore: Color,
)

val DarkVarsityExtendedColors = VarsityExtendedColors(
    liveAccent = Color(0xFF34D399),
    liveSurface = Color(0xFF064E3B),
    rankGold = Color(0xFFFBBF24),
    rankSurface = Color(0xFF422006),
    winBadge = Color(0xFF34D399),
    winSurface = Color(0xFF064E3B),
    lossBadge = Color(0xFFF87171),
    lossSurface = Color(0xFF450A0A),
    broadcastAccent = Color(0xFF38BDF8),
    broadcastSurface = Color(0xFF0C2D48),
    cardBorder = Color(0xFF23314A),
    mutedScore = Color(0xFF64748B),
)

val LightVarsityExtendedColors = VarsityExtendedColors(
    liveAccent = Color(0xFF059669),
    liveSurface = Color(0xFFD1FAE5),
    rankGold = Color(0xFFB45309),
    rankSurface = Color(0xFFFEF3C7),
    winBadge = Color(0xFF047857),
    winSurface = Color(0xFFD1FAE5),
    lossBadge = Color(0xFFDC2626),
    lossSurface = Color(0xFFFEE2E2),
    broadcastAccent = Color(0xFF0369A1),
    broadcastSurface = Color(0xFFE0F2FE),
    cardBorder = Color(0xFFD8E1EE),
    mutedScore = Color(0xFF94A3B8),
)

val LocalVarsityColors = staticCompositionLocalOf { DarkVarsityExtendedColors }
