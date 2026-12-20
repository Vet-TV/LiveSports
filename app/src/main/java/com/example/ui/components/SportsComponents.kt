package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsBaseball
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SportsFootball
import androidx.compose.material.icons.filled.SportsHockey
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SportsScore
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.repository.SportsDateFormatter
import com.example.model.CollegeSport
import com.example.model.Competitor
import com.example.model.Game
import com.example.model.GameState
import com.example.model.TeamBrief
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalVarsityColors
import com.example.ui.theme.ScoreDigitTextStyle

fun sportIcon(sport: CollegeSport): ImageVector = when (sport) {
    CollegeSport.NCAAM, CollegeSport.NCAAW -> Icons.Filled.SportsBasketball
    CollegeSport.NCAAF -> Icons.Filled.SportsFootball
    CollegeSport.HOCKEY -> Icons.Filled.SportsHockey
    CollegeSport.BASEBALL -> Icons.Filled.SportsBaseball
}

fun parseTeamColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val clean = hex.removePrefix("#")
    if (clean.length != 6) return null
    return try {
        Color(android.graphics.Color.parseColor("#$clean"))
    } catch (_: IllegalArgumentException) {
        null
    }
}

@Composable
fun SportSelectorRow(
    selectedSport: CollegeSport,
    onSelectSport: (CollegeSport) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(CollegeSport.entries, key = { it.name }) { sport ->
            val selected = sport == selectedSport
            val containerColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
            val contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val borderColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                LocalVarsityColors.current.cardBorder
            }

            Surface(
                onClick = { onSelectSport(sport) },
                modifier = Modifier.testTag("sport_chip_${sport.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                color = containerColor,
                contentColor = contentColor,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = sportIcon(sport),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(sport.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun TeamLogoBadge(
    team: TeamBrief,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val accentColor = remember(team.colorHex) { parseTeamColorOrNull(team.colorHex) }
    val bgColor = accentColor?.copy(alpha = 0.16f) ?: MaterialTheme.colorScheme.surfaceContainerHigh
    val borderColor = accentColor?.copy(alpha = 0.4f) ?: LocalVarsityColors.current.cardBorder

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!team.logoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = team.logoUrl,
                contentDescription = team.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(size * 0.74f)
                    .clip(CircleShape),
                error = {
                    TeamAbbreviationFallback(team.abbreviation)
                },
                loading = {
                    TeamAbbreviationFallback(team.abbreviation)
                },
            )
        } else {
            TeamAbbreviationFallback(team.abbreviation)
        }
    }
}

@Composable
private fun TeamAbbreviationFallback(abbreviation: String) {
    Text(
        text = abbreviation.take(4),
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
    )
}

@Composable
fun LivePulseBadge(
    label: String,
    modifier: Modifier = Modifier,
) {
    val varsityColors = LocalVarsityColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = varsityColors.liveSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(varsityColors.liveAccent),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = varsityColors.liveAccent,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun GameScoreCard(
    game: Game,
    favoriteTeamKeys: Set<String>,
    onClick: () -> Unit,
    onTeamClick: (TeamBrief) -> Unit,
    modifier: Modifier = Modifier,
) {
    val varsityColors = LocalVarsityColors.current
    val hasFavorite = game.away.team.favoriteKey in favoriteTeamKeys ||
        game.home.team.favoriteKey in favoriteTeamKeys

    val borderStroke = when {
        game.state == GameState.LIVE -> BorderStroke(1.2.dp, varsityColors.liveAccent.copy(alpha = 0.55f))
        hasFavorite -> BorderStroke(1.2.dp, varsityColors.rankGold.copy(alpha = 0.55f))
        else -> BorderStroke(1.dp, varsityColors.cardBorder)
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("game_card_${game.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = borderStroke,
        tonalElevation = if (game.state == GameState.LIVE) 4.dp else 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Optional Bowl / Championship / Tournament headline
            if (!game.headline.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = varsityColors.rankSurface,
                    ) {
                        Text(
                            text = game.headline.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = varsityColors.rankGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // Status & Broadcast Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    when (game.state) {
                        GameState.LIVE -> {
                            LivePulseBadge(
                                label = game.statusShort.ifBlank { stringResource(R.string.status_live) },
                            )
                        }
                        GameState.FINAL -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = game.statusShort.ifBlank { stringResource(R.string.status_final) }.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                        GameState.UPCOMING -> {
                            val timeText = remember(game.dateIso) {
                                SportsDateFormatter.formatGameTime(game.dateIso)
                            }.ifBlank { game.statusShort }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = timeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (hasFavorite) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = varsityColors.rankGold,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (!game.broadcast.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = varsityColors.broadcastSurface,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tv,
                                contentDescription = null,
                                tint = varsityColors.broadcastAccent,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = game.broadcast,
                                style = MaterialTheme.typography.labelSmall,
                                color = varsityColors.broadcastAccent,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Away Competitor Row
            CompetitorScoreRow(
                competitor = game.away,
                gameState = game.state,
                hasPossession = game.state == GameState.LIVE && game.possessionTeamId == game.away.team.id,
                isFavorite = game.away.team.favoriteKey in favoriteTeamKeys,
                onTeamClick = { onTeamClick(game.away.team) },
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )

            // Home Competitor Row
            CompetitorScoreRow(
                competitor = game.home,
                gameState = game.state,
                hasPossession = game.state == GameState.LIVE && game.possessionTeamId == game.home.team.id,
                isFavorite = game.home.team.favoriteKey in favoriteTeamKeys,
                onTeamClick = { onTeamClick(game.home.team) },
            )

            // Live Situation or Venue Footer
            if (game.state == GameState.LIVE && !game.situationText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = game.situationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = varsityColors.liveAccent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            } else if (!game.venue.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                val venueLine = listOfNotNull(game.venue, game.venueLocation).joinToString(" · ")
                Text(
                    text = venueLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CompetitorScoreRow(
    competitor: Competitor,
    gameState: GameState,
    hasPossession: Boolean,
    isFavorite: Boolean,
    onTeamClick: () -> Unit,
) {
    val varsityColors = LocalVarsityColors.current
    val isLoserOnFinal = gameState == GameState.FINAL && !competitor.isWinner
    val textColor = if (isLoserOnFinal) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val scoreColor = when {
        gameState == GameState.FINAL && competitor.isWinner -> varsityColors.liveAccent
        isLoserOnFinal -> varsityColors.mutedScore
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onTeamClick)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TeamLogoBadge(team = competitor.team, size = 38.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (competitor.rank != null) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = varsityColors.rankSurface,
                        ) {
                            Text(
                                text = "#${competitor.rank}",
                                style = MaterialTheme.typography.labelSmall,
                                color = varsityColors.rankGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = competitor.team.shortDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (competitor.isWinner || gameState != GameState.FINAL) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        },
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (hasPossession) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(varsityColors.liveAccent),
                        )
                    }
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = varsityColors.rankGold,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (competitor.team.nickname.isNotBlank() &&
                        competitor.team.nickname != competitor.team.shortDisplayName
                    ) {
                        Text(
                            text = competitor.team.nickname,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (!competitor.record.isNullOrBlank()) {
                        Text(
                            text = competitor.record,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        if (gameState != GameState.UPCOMING && !competitor.score.isNullOrBlank()) {
            Text(
                text = competitor.score,
                style = ScoreDigitTextStyle,
                color = scoreColor,
                textAlign = TextAlign.End,
            )
        } else {
            Text(
                text = competitor.team.abbreviation,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.SportsScore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_action_button"),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ErrorStateView(
    message: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.WifiOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.error_network_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message?.takeIf { it.isNotBlank() } ?: stringResource(R.string.error_network_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .height(48.dp)
                .testTag("error_retry_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_retry),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
fun ScoreboardSkeletonList(
    count: Int = 4,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmer_alpha",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(count) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, LocalVarsityColors.current.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .alpha(alpha),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .width(90.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    )
                    repeat(2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Box(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            )
                        }
                    }
                }
            }
        }
    }
}
