package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.SportsDateFormatter
import com.example.model.GameState
import com.example.model.TeamBrief
import com.example.ui.FollowingTeamCardModel
import com.example.ui.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.TeamLogoBadge
import com.example.ui.components.parseTeamColorOrNull
import com.example.ui.theme.LocalVarsityColors

@Composable
fun FollowingScreen(
    followingState: UiState<List<FollowingTeamCardModel>>,
    onTeamClick: (TeamBrief) -> Unit,
    onUnfollowKey: (String) -> Unit,
    onBrowseTeams: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.nav_following).uppercase(),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Pinned schools & upcoming matchups",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("refresh_following_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        when (followingState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                ErrorStateView(
                    message = followingState.message,
                    onRetry = onRefresh,
                )
            }

            is UiState.Success -> {
                val cards = followingState.data
                if (cards.isEmpty()) {
                    EmptyStateView(
                        title = stringResource(R.string.empty_following_title),
                        subtitle = stringResource(R.string.empty_following_subtitle),
                        actionLabel = stringResource(R.string.btn_browse_teams),
                        onAction = onBrowseTeams,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("following_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(cards, key = { it.team.favoriteKey }) { item ->
                            FollowingTeamCard(
                                item = item,
                                onClick = { onTeamClick(item.team) },
                                onUnfollow = { onUnfollowKey(item.team.favoriteKey) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowingTeamCard(
    item: FollowingTeamCardModel,
    onClick: () -> Unit,
    onUnfollow: () -> Unit,
) {
    val varsityColors = LocalVarsityColors.current
    val teamColor = remember(item.team.colorHex) { parseTeamColorOrNull(item.team.colorHex) }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("following_card_${item.team.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, varsityColors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(teamColor ?: MaterialTheme.colorScheme.primary),
                )
                Spacer(modifier = Modifier.width(12.dp))
                TeamLogoBadge(team = item.team, size = 46.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = item.sport.shortCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        if (!item.recordSummary.isNullOrBlank()) {
                            Text(
                                text = item.recordSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.team.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!item.standingSummary.isNullOrBlank()) {
                        Text(
                            text = item.standingSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onUnfollow,
                    modifier = Modifier.testTag("unfollow_team_${item.team.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = stringResource(R.string.unfollow_team),
                        tint = varsityColors.rankGold,
                    )
                }
            }

            val game = item.spotlightGame
            if (game != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (game.state == GameState.LIVE) {
                            LivePulseBadge(label = game.statusShort.ifBlank { "LIVE" })
                        } else if (!item.spotlightLabel.isNullOrBlank()) {
                            Text(
                                text = item.spotlightLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val prefix = when {
                            game.neutralSite -> "vs"
                            game.isHome -> "vs"
                            else -> "@"
                        }
                        val oppRank = game.opponentRank?.let { "#$it " }.orEmpty()
                        Text(
                            text = "$prefix $oppRank${game.opponent.shortDisplayName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = when (game.state) {
                            GameState.FINAL -> {
                                val wl = if (game.isWin == true) "W" else if (game.isWin == false) "L" else ""
                                val scoreStr = listOfNotNull(game.teamScore, game.opponentScore).joinToString("–")
                                "$wl $scoreStr · ${SportsDateFormatter.formatScheduleDate(game.dateIso)}"
                            }
                            GameState.LIVE -> {
                                val scoreStr = listOfNotNull(game.teamScore, game.opponentScore).joinToString("–")
                                listOfNotNull(scoreStr.takeIf { it.isNotBlank() }, game.broadcast).joinToString(" · ")
                            }
                            GameState.UPCOMING -> {
                                listOfNotNull(
                                    SportsDateFormatter.formatScheduleDateTime(game.dateIso).takeIf { it.isNotBlank() },
                                    game.broadcast,
                                ).joinToString(" · ")
                            }
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TeamLogoBadge(team = game.opponent, size = 32.dp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
