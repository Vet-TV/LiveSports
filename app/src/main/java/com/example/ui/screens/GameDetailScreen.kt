package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Tv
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.SportsDateFormatter
import com.example.model.Competitor
import com.example.model.Game
import com.example.model.GameDetail
import com.example.model.GameState
import com.example.model.PlayerLeader
import com.example.model.StatComparison
import com.example.model.TeamBrief
import com.example.ui.UiState
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.TeamLogoBadge
import com.example.ui.components.parseTeamColorOrNull
import com.example.ui.theme.HeroScoreDigitTextStyle
import com.example.ui.theme.LocalVarsityColors
import com.example.ui.theme.MonoStatTextStyle
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GameDetailScreen(
    detailState: UiState<GameDetail>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onTeamClick: (TeamBrief) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("game_detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = stringResource(R.string.game_detail_title).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("game_detail_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (detailState) {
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
                        message = detailState.message,
                        onRetry = onRefresh,
                        modifier = Modifier.navigationBarsPadding(),
                    )
                }

                is UiState.Success -> {
                    val detail = detailState.data
                    val game = detail.game
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .testTag("game_detail_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Hero Matchup Scoreboard Card
                        item(key = "hero_scoreboard") {
                            GameHeroBoard(
                                game = game,
                                onTeamClick = onTeamClick,
                            )
                        }

                        // Period-by-Period Linescore
                        if (game.away.linescores.isNotEmpty() || game.home.linescores.isNotEmpty()) {
                            item(key = "linescore") {
                                LinescoreCard(game = game)
                            }
                        }

                        // Game Leaders
                        if (detail.leaders.isNotEmpty()) {
                            item(key = "leaders") {
                                LeadersCard(leaders = detail.leaders)
                            }
                        }

                        // Team Comparison Stats
                        if (detail.stats.isNotEmpty()) {
                            item(key = "team_stats") {
                                TeamStatsCard(
                                    game = game,
                                    stats = detail.stats,
                                )
                            }
                        }

                        // Matchup Info Card
                        item(key = "game_info") {
                            MatchupInfoCard(
                                game = game,
                                attendance = detail.attendance,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameHeroBoard(
    game: Game,
    onTeamClick: (TeamBrief) -> Unit,
) {
    val varsityColors = LocalVarsityColors.current
    val awayColor = remember(game.away.team.colorHex) { parseTeamColorOrNull(game.away.team.colorHex) }
        ?: MaterialTheme.colorScheme.primary
    val homeColor = remember(game.home.team.colorHex) { parseTeamColorOrNull(game.home.team.colorHex) }
        ?: MaterialTheme.colorScheme.tertiary

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (game.state == GameState.LIVE) {
                varsityColors.liveAccent.copy(alpha = 0.6f)
            } else {
                varsityColors.cardBorder
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            awayColor.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.surfaceContainer,
                            homeColor.copy(alpha = 0.16f),
                        )
                    )
                )
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!game.headline.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = varsityColors.rankSurface,
                    modifier = Modifier.padding(bottom = 10.dp),
                ) {
                    Text(
                        text = game.headline.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = varsityColors.rankGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Status Pill
            when (game.state) {
                GameState.LIVE -> LivePulseBadge(label = game.statusDetail.ifBlank { "LIVE" })
                GameState.FINAL -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = game.statusDetail.ifBlank { stringResource(R.string.status_final) }.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                GameState.UPCOMING -> {
                    val dateTime = remember(game.dateIso) {
                        SportsDateFormatter.formatScheduleDateTime(game.dateIso)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = dateTime.ifBlank { game.statusDetail },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Two-Team Hero Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HeroTeamColumn(
                    competitor = game.away,
                    gameState = game.state,
                    onClick = { onTeamClick(game.away.team) },
                    modifier = Modifier.weight(1f),
                )

                // Center Scores or VS
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    if (game.state == GameState.UPCOMING) {
                        Text(
                            text = "VS",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = game.away.score ?: "0",
                                style = HeroScoreDigitTextStyle,
                                color = if (game.state == GameState.FINAL && !game.away.isWinner) {
                                    varsityColors.mutedScore
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Text(
                                text = "–",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = game.home.score ?: "0",
                                style = HeroScoreDigitTextStyle,
                                color = if (game.state == GameState.FINAL && !game.home.isWinner) {
                                    varsityColors.mutedScore
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }

                HeroTeamColumn(
                    competitor = game.home,
                    gameState = game.state,
                    onClick = { onTeamClick(game.home.team) },
                    modifier = Modifier.weight(1f),
                )
            }

            if (game.state == GameState.LIVE && !game.situationText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = game.situationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = varsityColors.liveAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Tap either school to open full season schedule",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeroTeamColumn(
    competitor: Competitor,
    gameState: GameState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val varsityColors = LocalVarsityColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TeamLogoBadge(team = competitor.team, size = 56.dp)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (competitor.rank != null) {
                Text(
                    text = "#${competitor.rank} ",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = varsityColors.rankGold,
                )
            }
            Text(
                text = competitor.team.shortDisplayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (gameState == GameState.FINAL && !competitor.isWinner) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!competitor.record.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = competitor.record,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LinescoreCard(game: Game) {
    val varsityColors = LocalVarsityColors.current
    val periodCount = maxOf(
        game.away.linescores.size,
        game.home.linescores.size,
        game.sport.totalRegularPeriods.coerceAtMost(4),
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, varsityColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.section_linescore).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_team),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(2f),
                )
                for (p in 1..periodCount) {
                    val label = if (p > game.sport.totalRegularPeriods) {
                        val otNum = p - game.sport.totalRegularPeriods
                        if (otNum == 1) "OT" else "${otNum}OT"
                    } else {
                        "${game.sport.periodPrefix}$p"
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = stringResource(R.string.label_total),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1.2f),
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            LinescoreTeamRow(competitor = game.away, periodCount = periodCount)
            Spacer(modifier = Modifier.height(8.dp))
            LinescoreTeamRow(competitor = game.home, periodCount = periodCount)
        }
    }
}

@Composable
private fun LinescoreTeamRow(
    competitor: Competitor,
    periodCount: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = competitor.team.abbreviation,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(2f),
        )
        for (idx in 0 until periodCount) {
            val valStr = competitor.linescores.getOrNull(idx) ?: "–"
            Text(
                text = valStr,
                style = MonoStatTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = competitor.score ?: "–",
            style = MonoStatTextStyle,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.2f),
        )
    }
}

@Composable
private fun LeadersCard(leaders: List<PlayerLeader>) {
    val varsityColors = LocalVarsityColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, varsityColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.section_leaders).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            leaders.forEachIndexed { index, leader ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!leader.headshotUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = leader.headshotUrl,
                            contentDescription = leader.athleteName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = leader.teamAbbreviation.take(3),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = leader.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = leader.athleteName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = listOfNotNull(
                                leader.teamAbbreviation.takeIf { it.isNotBlank() },
                                leader.position,
                            ).joinToString(" · ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = leader.statLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (index < leaders.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun TeamStatsCard(
    game: Game,
    stats: List<StatComparison>,
) {
    val varsityColors = LocalVarsityColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, varsityColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = game.away.team.abbreviation,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.section_team_stats).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = game.home.team.abbreviation,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            stats.forEachIndexed { idx, stat ->
                val awayNum = extractLeadingNumber(stat.awayValue)
                val homeNum = extractLeadingNumber(stat.homeValue)
                val total = (awayNum + homeNum).takeIf { it > 0f } ?: 1f
                val awayRatio = (awayNum / total).coerceIn(0.08f, 0.92f)

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stat.awayValue,
                            style = MonoStatTextStyle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stat.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        Text(
                            text = stat.homeValue,
                            style = MonoStatTextStyle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(awayRatio)
                                .height(6.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f - awayRatio)
                                .height(6.dp)
                                .background(MaterialTheme.colorScheme.tertiary),
                        )
                    }
                }
                if (idx < stats.lastIndex) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun MatchupInfoCard(
    game: Game,
    attendance: Int?,
) {
    val varsityColors = LocalVarsityColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, varsityColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.section_game_info).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (!game.venue.isNullOrBlank()) {
                val loc = listOfNotNull(game.venue, game.venueLocation).joinToString(" · ")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = loc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (!game.broadcast.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tv,
                        contentDescription = null,
                        tint = varsityColors.broadcastAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Broadcast: ${game.broadcast}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (attendance != null) {
                val formatted = remember(attendance) {
                    NumberFormat.getIntegerInstance(Locale.getDefault()).format(attendance)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.People,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Attendance: $formatted",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

private fun extractLeadingNumber(raw: String): Float {
    val match = Regex("""\d+(\.\d+)?""").find(raw)
    return match?.value?.toFloatOrNull() ?: 0f
}
