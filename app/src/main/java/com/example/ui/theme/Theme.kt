package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val VarsityDarkColorScheme = darkColorScheme(
    primary = TurfEmerald,
    onPrimary = OnTurfEmerald,
    primaryContainer = TurfEmeraldContainer,
    onPrimaryContainer = StadiumWhite,
    secondary = VarsityGold,
    onSecondary = NightBackground,
    secondaryContainer = VarsityGoldContainer,
    onSecondaryContainer = StadiumWhite,
    tertiary = BroadcastCyan,
    onTertiary = NightBackground,
    background = NightBackground,
    onBackground = StadiumWhite,
    surface = NightSurface,
    onSurface = StadiumWhite,
    surfaceVariant = NightSurfaceContainerHigh,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = NightBackground,
    surfaceContainerLow = NightSurfaceContainerLow,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceContainerHigh,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = LiveCrimson,
    onError = StadiumWhite,
)

private val VarsityLightColorScheme = lightColorScheme(
    primary = TurfEmeraldDark,
    onPrimary = DaySurface,
    primaryContainer = LightVarsityExtendedColors.liveSurface,
    onPrimaryContainer = DayInk,
    secondary = VarsityGoldDark,
    onSecondary = DaySurface,
    secondaryContainer = LightVarsityExtendedColors.rankSurface,
    onSecondaryContainer = DayInk,
    tertiary = BroadcastCyanDark,
    onTertiary = DaySurface,
    background = DayBackground,
    onBackground = DayInk,
    surface = DaySurface,
    onSurface = DayInk,
    surfaceVariant = DaySurfaceContainerHigh,
    onSurfaceVariant = DayMuted,
    surfaceContainerLowest = DaySurface,
    surfaceContainerLow = DaySurfaceContainerLow,
    surfaceContainer = DaySurfaceContainer,
    surfaceContainerHigh = DaySurfaceContainerHigh,
    outline = DayOutline,
    outlineVariant = DayOutlineVariant,
    error = LiveCrimsonDark,
    onError = DaySurface,
)

val VarsityShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VarsityTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) VarsityDarkColorScheme else VarsityLightColorScheme
    val extendedColors = if (darkTheme) DarkVarsityExtendedColors else LightVarsityExtendedColors

    CompositionLocalProvider(LocalVarsityColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VarsityTypography,
            shapes = VarsityShapes,
            content = content,
        )
    }
}
