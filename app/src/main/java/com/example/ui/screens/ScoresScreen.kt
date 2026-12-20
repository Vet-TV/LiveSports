package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.SportsDateFormatter
import com.example.model.CollegeSport
import com.example.model.Game
import com.example.model.GameState
import com.example.model.ScoreboardFilter
import com.example.model.TeamBrief
import com.example.ui.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.GameScoreCard
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.ScoreboardSkeletonList
import com.example.ui.components.SportSelectorRow
import com.example.ui.theme.LocalVarsityColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoresScreen(
    selectedSport: CollegeSport,
    selectedDayOffset: Int,
    selectedFilter: ScoreboardFilter,
    scoreboardState: UiState<List<Game>>,
    isRefreshing: Boolean,
    lastUpdatedLabel: String?,
    favoriteTeamKeys: Set<String>,
    isDarkTheme: Boolean,
    onSelectSport: (CollegeSport) -> Unit,
    onSelectDayOffset: (Int) -> Unit,
    onShiftDay: (Int) -> Unit,
    onSelectFilter: (ScoreboardFilter) -> Unit,
    onRefresh: () -> Unit,
    onToggleTheme: () -> Unit,
    onGameClick: (Game) -> Unit,
    onTeamClick: (TeamBrief) -> Unit,
    onBrowseTeams: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allGames = (scoreboardState as? UiState.Success)?.data.orEmpty()
    val liveCount = remember(allGames) { allGames.count { it.state == GameState.LIVE } }
    val filteredGames = remember(allGames, selectedFilter, favoriteTeamKeys) {
        when (selectedFilter) {
            ScoreboardFilter.ALL -> allGames
            ScoreboardFilter.LIVE -> allGames.filter { it.state == GameState.LIVE }
            ScoreboardFilter.TOP_25 -> allGames.filter { it.isTop25Matchup }
            ScoreboardFilter.FOLLOWING -> allGames.filter {
                it.away.team.favoriteKey in favoriteTeamKeys || it.home.team.favoriteKey in favoriteTeamKeys
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 660.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("scores_list"),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                // Hero Stadium Broadcast Header
                item(key = "hero_header") {
                    StadiumHeroHeader(
                        liveCount = liveCount,
                        lastUpdatedLabel = lastUpdatedLabel,
                        isRefreshing = isRefreshing,
                        isDarkTheme = isDarkTheme,
                        onRefresh = onRefresh,
                        onToggleTheme = onToggleTheme,
                    )
                }

                // Sport Selector
                item(key = "sport_selector") {
                    Spacer(modifier = Modifier.height(14.dp))
                    SportSelectorRow(
                        selectedSport = selectedSport,
                        onSelectSport = onSelectSport,
                    )
                }

                // Date Strip Selector
                item(key = "date_strip") {
                    Spacer(modifier = Modifier.height(14.dp))
                    DateStripBar(
                        selectedDayOffset = selectedDayOffset,
                        onSelectDayOffset = onSelectDayOffset,
                        onShiftDay = onShiftDay,
                    )
                }

                // Filter Chips
                item(key = "filter_chips") {
                    Spacer(modifier = Modifier.height(12.dp))
                    ScoreboardFilterRow(
                        selectedFilter = selectedFilter,
                        liveCount = liveCount,
                        followingCount = favoriteTeamKeys.size,
                        onSelectFilter = onSelectFilter,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Scoreboard Body
                when (scoreboardState) {
                    is UiState.Loading -> {
                        item(key = "loading_skeleton") {
                            ScoreboardSkeletonList()
                        }
                    }

                    is UiState.Error -> {
                        item(key = "error_state") {
                            ErrorStateView(
                                message = scoreboardState.message,
                                onRetry = onRefresh,
                            )
                        }
                    }

                    is UiState.Success -> {
                        if (filteredGames.isEmpty()) {
                            item(key = "empty_state") {
                                val (title, subtitle, ctaLabel, ctaAction) = if (
                                    selectedFilter == ScoreboardFilter.FOLLOWING && favoriteTeamKeys.isEmpty()
                                ) {
                                    Quad(
                                        stringResource(R.string.empty_following_title),
                                        stringResource(R.string.empty_following_subtitle),
                                        stringResource(R.string.btn_browse_teams),
                                        onBrowseTeams,
                                    )
                                } else {
                                    Quad(
                                        stringResource(R.string.empty_games_title),
                                        stringResource(R.string.empty_games_subtitle),
                                        if (selectedFilter != ScoreboardFilter.ALL) stringResource(R.string.filter_all) else null,
                                        if (selectedFilter != ScoreboardFilter.ALL) {
                                            { onSelectFilter(ScoreboardFilter.ALL) }
                                        } else null,
                                    )
                                }
                                EmptyStateView(
                                    title = title,
                                    subtitle = subtitle,
                                    actionLabel = ctaLabel,
                                    onAction = ctaAction,
                                )
                            }
                        } else {
                            val liveGames = filteredGames.filter { it.state == GameState.LIVE }
                            val upcomingGames = filteredGames.filter { it.state == GameState.UPCOMING }
                            val finalGames = filteredGames.filter { it.state == GameState.FINAL }

                            if (liveGames.isNotEmpty()) {
                                item(key = "header_live") {
                                    ScoreSectionHeader(
                                        title = stringResource(R.string.status_live),
                                        count = liveGames.size,
                                        isLive = true,
                                    )
                                }
                                gameSectionItems(
                                    prefix = "live",
                                    games = liveGames,
                                    isWide = isWide,
                                    favoriteTeamKeys = favoriteTeamKeys,
                                    onGameClick = onGameClick,
                                    onTeamClick = onTeamClick,
                                )
                            }

                            if (upcomingGames.isNotEmpty()) {
                                item(key = "header_upcoming") {
                                    ScoreSectionHeader(
                                        title = stringResource(R.string.status_upcoming),
                                        count = upcomingGames.size,
                                        isLive = false,
                                    )
                                }
                                gameSectionItems(
                                    prefix = "upcoming",
                                    games = upcomingGames,
                                    isWide = isWide,
                                    favoriteTeamKeys = favoriteTeamKeys,
                                    onGameClick = onGameClick,
                                    onTeamClick = onTeamClick,
                                )
                            }

                            if (finalGames.isNotEmpty()) {
                                item(key = "header_final") {
                                    ScoreSectionHeader(
                                        title = stringResource(R.string.status_final),
                                        count = finalGames.size,
                                        isLive = false,
                                    )
                                }
                                gameSectionItems(
                                    prefix = "final",
                                    games = finalGames,
                                    isWide = isWide,
                                    favoriteTeamKeys = favoriteTeamKeys,
                                    onGameClick = onGameClick,
                                    onTeamClick = onTeamClick,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun androidx.compose.foundation.lazy.LazyListScope.gameSectionItems(
    prefix: String,
    games: List<Game>,
    isWide: Boolean,
    favoriteTeamKeys: Set<String>,
    onGameClick: (Game) -> Unit,
    onTeamClick: (TeamBrief) -> Unit,
) {
    if (isWide) {
        val rows = games.chunked(2)
        items(rows, key = { row -> "${prefix}_${row.first().id}" }) { rowGames ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowGames.forEach { game ->
                    GameScoreCard(
                        game = game,
                        favoriteTeamKeys = favoriteTeamKeys,
                        onClick = { onGameClick(game) },
                        onTeamClick = onTeamClick,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowGames.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    } else {
        items(games, key = { "${prefix}_${it.id}" }) { game ->
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                GameScoreCard(
                    game = game,
                    favoriteTeamKeys = favoriteTeamKeys,
                    onClick = { onGameClick(game) },
                    onTeamClick = onTeamClick,
                )
            }
        }
    }
}

@Composable
private fun StadiumHeroHeader(
    liveCount: Int,
    lastUpdatedLabel: String?,
    isRefreshing: Boolean,
    isDarkTheme: Boolean,
    onRefresh: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_stadium_banner_1797791943686),
            contentDescription = stringResource(R.string.cd_stadium_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xAA090D16),
                            Color(0xCC090D16),
                            bg,
                        )
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_scores_button"),
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                                tint = Color.White,
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("toggle_theme_button"),
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = stringResource(R.string.action_toggle_theme),
                            tint = Color.White,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(visible = liveCount > 0) {
                    LivePulseBadge(label = "$liveCount LIVE")
                }
                if (!lastUpdatedLabel.isNullOrBlank()) {
                    Text(
                        text = "Updated $lastUpdatedLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDarkTheme) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DateStripBar(
    selectedDayOffset: Int,
    onSelectDayOffset: (Int) -> Unit,
    onShiftDay: (Int) -> Unit,
) {
    val offsets = remember { (-5..5).toList() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 3)

    LaunchedEffect(selectedDayOffset) {
        val targetIndex = offsets.indexOf(selectedDayOffset)
        if (targetIndex >= 0) {
            listState.animateScrollToItem((targetIndex - 1).coerceAtLeast(0))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { onShiftDay(-1) },
            modifier = Modifier.testTag("prev_day_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.action_prev_day),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            items(offsets, key = { it }) { offset ->
                val (dow, dateStr) = remember(offset) { SportsDateFormatter.dayChipLabel(offset) }
                val selected = offset == selectedDayOffset
                Surface(
                    onClick = { onSelectDayOffset(offset) },
                    modifier = Modifier.testTag("date_chip_$offset"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        Color.Transparent
                    },
                    border = if (selected) {
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(1.dp, LocalVarsityColors.current.cardBorder.copy(alpha = 0.6f))
                    },
                ) {
                    Column(
                        modifier = Modifier
                            .height(50.dp)
                            .padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = dow,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }

        IconButton(
            onClick = { onShiftDay(1) },
            modifier = Modifier.testTag("next_day_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.action_next_day),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ScoreboardFilterRow(
    selectedFilter: ScoreboardFilter,
    liveCount: Int,
    followingCount: Int,
    onSelectFilter: (ScoreboardFilter) -> Unit,
) {
    val filters = listOf(
        ScoreboardFilter.ALL to stringResource(R.string.filter_all),
        ScoreboardFilter.LIVE to if (liveCount > 0) "${stringResource(R.string.filter_live)} ($liveCount)" else stringResource(R.string.filter_live),
        ScoreboardFilter.TOP_25 to stringResource(R.string.filter_top25),
        ScoreboardFilter.FOLLOWING to if (followingCount > 0) "${stringResource(R.string.filter_following)} ($followingCount)" else stringResource(R.string.filter_following),
    )

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(filters, key = { it.first.name }) { (filter, label) ->
            val selected = filter == selectedFilter
            Surface(
                onClick = { onSelectFilter(filter) },
                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        LocalVarsityColors.current.cardBorder
                    },
                ),
            ) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreSectionHeader(
    title: String,
    count: Int,
    isLive: Boolean,
) {
    val varsityColors = LocalVarsityColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isLive) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(varsityColors.liveAccent),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = if (isLive) varsityColors.liveAccent else MaterialTheme.colorScheme.onSurface,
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
