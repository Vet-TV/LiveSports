package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.SportsDateFormatter
import com.example.model.CollegeSport
import com.example.model.GameState
import com.example.model.ScheduleGame
import com.example.model.TeamBrief
import com.example.model.TeamScheduleDetail
import com.example.ui.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.TeamLogoBadge
import com.example.ui.components.parseTeamColorOrNull
import com.example.ui.theme.LocalVarsityColors
import com.example.ui.theme.MonoStatTextStyle

@Composable
fun TeamScheduleScreen(
    scheduleState: UiState<TeamScheduleDetail>,
    fallbackTeam: TeamBrief?,
    favoriteTeamKeys: Set<String>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleFavorite: (TeamBrief) -> Unit,
    onGameClick: (CollegeSport, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val resolvedTeam = (scheduleState as? UiState.Success)?.data?.team ?: fallbackTeam
    val isFavorite = resolvedTeam != null && resolvedTeam.favoriteKey in favoriteTeamKeys
    val varsityColors = LocalVarsityColors.current
    val teamAccent = remember(resolvedTeam?.colorHex) {
        parseTeamColorOrNull(resolvedTeam?.colorHex)
    } ?: MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
        ) {
            // Team Hero Top Header with team-color gradient glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                teamAccent.copy(alpha = 0.28f),
                                MaterialTheme.colorScheme.background,
                            )
                        )
                    )
                    .statusBarsPadding(),
            ) {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("schedule_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("schedule_refresh_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.action_refresh),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (resolvedTeam != null) {
                                IconButton(
                                    onClick = { onToggleFavorite(resolvedTeam) },
                                    modifier = Modifier.testTag("schedule_favorite_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = if (isFavorite) {
                                            stringResource(R.string.unfollow_team)
                                        } else {
                                            stringResource(R.string.follow_team)
                                        },
                                        tint = if (isFavorite) varsityColors.rankGold else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    if (resolvedTeam != null) {
                        val detail = (scheduleState as? UiState.Success)?.data
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TeamLogoBadge(team = resolvedTeam, size = 64.dp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = resolvedTeam.sport.shortCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                    if (!detail?.seasonDisplayName.isNullOrBlank()) {
                                        Text(
                                            text = detail?.seasonDisplayName.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = resolvedTeam.displayName,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val recordBits = listOfNotNull(
                                    detail?.recordSummary?.takeIf { it.isNotBlank() },
                                    detail?.standingSummary?.takeIf { it.isNotBlank() },
                                )
                                if (recordBits.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = recordBits.joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Body
            when (scheduleState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is UiState.Error -> {
                    ErrorStateView(
                        message = scheduleState.message,
                        onRetry = onRefresh,
                        modifier = Modifier.navigationBarsPadding(),
                    )
                }

                is UiState.Success -> {
                    val games = scheduleState.data.games
                    if (games.isEmpty()) {
                        EmptyStateView(
                            title = stringResource(R.string.empty_schedule_title),
                            subtitle = stringResource(R.string.empty_schedule_subtitle),
                            modifier = Modifier.navigationBarsPadding(),
                        )
                    } else {
                        val liveGames = remember(games) { games.filter { it.state == GameState.LIVE } }
                        val upcomingGames = remember(games) { games.filter { it.state == GameState.UPCOMING } }
                        val completedGames = remember(games) { games.filter { it.state == GameState.FINAL }.reversed() }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .testTag("team_schedule_list"),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (liveGames.isNotEmpty()) {
                                item(key = "sec_live") {
                                    ScheduleSectionTitle(
                                        title = stringResource(R.string.schedule_live),
                                        count = liveGames.size,
                                        accent = varsityColors.liveAccent,
                                    )
                                }
                                items(liveGames, key = { "live_${it.eventId}" }) { game ->
                                    ScheduleGameRowCard(
                                        game = game,
                                        onClick = { onGameClick(game.sport, game.eventId) },
                                    )
                                }
                            }

                            if (upcomingGames.isNotEmpty()) {
                                item(key = "sec_upcoming") {
                                    ScheduleSectionTitle(
                                        title = stringResource(R.string.schedule_upcoming),
                                        count = upcomingGames.size,
                                        accent = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                items(upcomingGames, key = { "up_${it.eventId}" }) { game ->
                                    ScheduleGameRowCard(
                                        game = game,
                                        onClick = { onGameClick(game.sport, game.eventId) },
                                    )
                                }
                            }

                            if (completedGames.isNotEmpty()) {
                                item(key = "sec_completed") {
                                    ScheduleSectionTitle(
                                        title = stringResource(R.string.schedule_completed),
                                        count = completedGames.size,
                                        accent = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                items(completedGames, key = { "done_${it.eventId}" }) { game ->
                                    ScheduleGameRowCard(
                                        game = game,
                                        onClick = { onGameClick(game.sport, game.eventId) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleSectionTitle(
    title: String,
    count: Int,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleLarge,
            color = accent,
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun ScheduleGameRowCard(
    game: ScheduleGame,
    onClick: () -> Unit,
) {
    val varsityColors = LocalVarsityColors.current
    val dateLabel = remember(game.dateIso) {
        SportsDateFormatter.formatScheduleDate(game.dateIso)
    }
    val timeLabel = remember(game.dateIso) {
        SportsDateFormatter.formatGameTime(game.dateIso)
    }

    val locationBadge = when {
        game.neutralSite -> stringResource(R.string.label_neutral)
        game.isHome -> stringResource(R.string.label_home)
        else -> stringResource(R.string.label_away)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("schedule_game_${game.eventId}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (game.state == GameState.LIVE) {
                varsityColors.liveAccent.copy(alpha = 0.6f)
            } else {
                varsityColors.cardBorder
            },
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (!game.headline.isNullOrBlank()) {
                Text(
                    text = game.headline.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = varsityColors.rankGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Date Column
                Column(
                    modifier = Modifier.width(74.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = dateLabel.ifBlank { "TBD" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    if (game.state == GameState.UPCOMING && timeLabel.isNotBlank()) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    } else if (game.state == GameState.LIVE) {
                        Spacer(modifier = Modifier.height(2.dp))
                        LivePulseBadge(label = "LIVE")
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Opponent info
                TeamLogoBadge(team = game.opponent, size = 34.dp)
                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = locationBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (game.opponentRank != null) {
                            Text(
                                text = "#${game.opponentRank}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = varsityColors.rankGold,
                            )
                        }
                        Text(
                            text = game.opponent.shortDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!game.venue.isNullOrBlank()) {
                        Text(
                            text = game.venue,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right Outcome / Broadcast
                when (game.state) {
                    GameState.FINAL -> {
                        val isWin = game.isWin
                        val badgeBg = when (isWin) {
                            true -> varsityColors.winSurface
                            false -> varsityColors.lossSurface
                            null -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val badgeText = when (isWin) {
                            true -> varsityColors.winBadge
                            false -> varsityColors.lossBadge
                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val wlPrefix = when (isWin) {
                            true -> "W"
                            false -> "L"
                            null -> ""
                        }
                        val scorePair = listOfNotNull(game.teamScore, game.opponentScore).joinToString("–")
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeBg,
                        ) {
                            Text(
                                text = "$wlPrefix $scorePair".trim(),
                                style = MonoStatTextStyle,
                                fontWeight = FontWeight.Bold,
                                color = badgeText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }

                    GameState.LIVE -> {
                        val scorePair = listOfNotNull(game.teamScore, game.opponentScore).joinToString("–")
                        Column(horizontalAlignment = Alignment.End) {
                            if (scorePair.isNotBlank()) {
                                Text(
                                    text = scorePair,
                                    style = MonoStatTextStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = varsityColors.liveAccent,
                                )
                            }
                            if (game.statusShort.isNotBlank()) {
                                Text(
                                    text = game.statusShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    GameState.UPCOMING -> {
                        if (!game.broadcast.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = varsityColors.broadcastSurface,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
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
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
