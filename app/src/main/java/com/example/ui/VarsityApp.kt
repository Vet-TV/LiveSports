package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Scoreboard
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.FollowingScreen
import com.example.ui.screens.GameDetailScreen
import com.example.ui.screens.ScoresScreen
import com.example.ui.screens.TeamScheduleScreen
import com.example.ui.screens.TeamsScreen

private data class NavItemSpec(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_ITEMS = listOf(
    NavItemSpec(
        tab = MainTab.SCORES,
        labelRes = R.string.nav_scores,
        selectedIcon = Icons.Filled.Scoreboard,
        unselectedIcon = Icons.Outlined.Scoreboard,
        testTag = "nav_scores",
    ),
    NavItemSpec(
        tab = MainTab.TEAMS,
        labelRes = R.string.nav_teams,
        selectedIcon = Icons.Filled.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTag = "nav_teams",
    ),
    NavItemSpec(
        tab = MainTab.FOLLOWING,
        labelRes = R.string.nav_following,
        selectedIcon = Icons.Filled.Star,
        unselectedIcon = Icons.Outlined.StarOutline,
        testTag = "nav_following",
    ),
)

@Composable
fun VarsityApp(
    viewModel: SportsViewModel,
    modifier: Modifier = Modifier,
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val overlayStack by viewModel.overlayStack.collectAsStateWithLifecycle()
    val selectedSport by viewModel.selectedSport.collectAsStateWithLifecycle()
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val favoriteTeamKeys by viewModel.favoriteTeamKeys.collectAsStateWithLifecycle()
    val selectedDayOffset by viewModel.selectedDayOffset.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val scoreboardState by viewModel.scoreboardState.collectAsStateWithLifecycle()
    val isRefreshingScoreboard by viewModel.isRefreshingScoreboard.collectAsStateWithLifecycle()
    val lastUpdatedLabel by viewModel.lastUpdatedLabel.collectAsStateWithLifecycle()
    val teamsState by viewModel.teamsState.collectAsStateWithLifecycle()
    val teamSearchQuery by viewModel.teamSearchQuery.collectAsStateWithLifecycle()
    val followingState by viewModel.followingState.collectAsStateWithLifecycle()
    val teamScheduleState by viewModel.teamScheduleState.collectAsStateWithLifecycle()
    val gameDetailState by viewModel.gameDetailState.collectAsStateWithLifecycle()

    val topOverlay = overlayStack.lastOrNull()

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            if (useNavRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        followingCount = favoriteTeamKeys.size,
                                    )
                                },
                                label = { Text(text = stringResource(item.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        MainTabHost(
                            selectedTab = selectedTab,
                            selectedSport = selectedSport,
                            selectedDayOffset = selectedDayOffset,
                            selectedFilter = selectedFilter,
                            scoreboardState = scoreboardState,
                            isRefreshingScoreboard = isRefreshingScoreboard,
                            lastUpdatedLabel = lastUpdatedLabel,
                            teamsState = teamsState,
                            teamSearchQuery = teamSearchQuery,
                            followingState = followingState,
                            favoriteTeamKeys = favoriteTeamKeys,
                            isDarkTheme = isDarkTheme,
                            viewModel = viewModel,
                        )
                    }
                }
            } else {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    modifier = Modifier.testTag(item.testTag),
                                    icon = {
                                        NavTabIcon(
                                            item = item,
                                            selected = selected,
                                            followingCount = favoriteTeamKeys.size,
                                        )
                                    },
                                    label = { Text(text = stringResource(item.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        MainTabHost(
                            selectedTab = selectedTab,
                            selectedSport = selectedSport,
                            selectedDayOffset = selectedDayOffset,
                            selectedFilter = selectedFilter,
                            scoreboardState = scoreboardState,
                            isRefreshingScoreboard = isRefreshingScoreboard,
                            lastUpdatedLabel = lastUpdatedLabel,
                            teamsState = teamsState,
                            teamSearchQuery = teamSearchQuery,
                            followingState = followingState,
                            favoriteTeamKeys = favoriteTeamKeys,
                            isDarkTheme = isDarkTheme,
                            viewModel = viewModel,
                        )
                    }
                }
            }
        }

        // Detail overlays (Team Schedule & Game Center)
        when (topOverlay) {
            is DetailOverlay.TeamSchedule -> {
                TeamScheduleScreen(
                    scheduleState = teamScheduleState,
                    fallbackTeam = topOverlay.fallbackTeam,
                    favoriteTeamKeys = favoriteTeamKeys,
                    onBack = { viewModel.popOverlay() },
                    onRefresh = { viewModel.refreshCurrentOverlay() },
                    onToggleFavorite = { viewModel.toggleFavoriteTeam(it) },
                    onGameClick = { sport, eventId ->
                        viewModel.openGameCenterById(sport, eventId)
                    },
                )
            }

            is DetailOverlay.GameCenter -> {
                GameDetailScreen(
                    detailState = gameDetailState,
                    onBack = { viewModel.popOverlay() },
                    onRefresh = { viewModel.refreshCurrentOverlay() },
                    onTeamClick = { team -> viewModel.openTeamSchedule(team) },
                )
            }

            null -> Unit
        }
    }
}

@Composable
private fun NavTabIcon(
    item: NavItemSpec,
    selected: Boolean,
    followingCount: Int,
) {
    val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
    if (item.tab == MainTab.FOLLOWING && followingCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text(text = followingCount.coerceAtMost(99).toString())
                }
            }
        ) {
            Icon(imageVector = iconVector, contentDescription = null)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = null)
    }
}

@Composable
private fun MainTabHost(
    selectedTab: MainTab,
    selectedSport: com.example.model.CollegeSport,
    selectedDayOffset: Int,
    selectedFilter: com.example.model.ScoreboardFilter,
    scoreboardState: UiState<List<com.example.model.Game>>,
    isRefreshingScoreboard: Boolean,
    lastUpdatedLabel: String?,
    teamsState: UiState<List<com.example.model.TeamBrief>>,
    teamSearchQuery: String,
    followingState: UiState<List<FollowingTeamCardModel>>,
    favoriteTeamKeys: Set<String>,
    isDarkTheme: Boolean,
    viewModel: SportsViewModel,
) {
    Crossfade(
        targetState = selectedTab,
        animationSpec = tween(durationMillis = 200),
        label = "main_tab_crossfade",
    ) { tab ->
        when (tab) {
            MainTab.SCORES -> {
                ScoresScreen(
                    selectedSport = selectedSport,
                    selectedDayOffset = selectedDayOffset,
                    selectedFilter = selectedFilter,
                    scoreboardState = scoreboardState,
                    isRefreshing = isRefreshingScoreboard,
                    lastUpdatedLabel = lastUpdatedLabel,
                    favoriteTeamKeys = favoriteTeamKeys,
                    isDarkTheme = isDarkTheme,
                    onSelectSport = viewModel::selectSport,
                    onSelectDayOffset = viewModel::selectDayOffset,
                    onShiftDay = viewModel::shiftDay,
                    onSelectFilter = viewModel::selectFilter,
                    onRefresh = viewModel::refreshScoreboard,
                    onToggleTheme = viewModel::toggleDarkTheme,
                    onGameClick = viewModel::openGameCenter,
                    onTeamClick = viewModel::openTeamSchedule,
                    onBrowseTeams = { viewModel.selectTab(MainTab.TEAMS) },
                )
            }

            MainTab.TEAMS -> {
                TeamsScreen(
                    selectedSport = selectedSport,
                    teamsState = teamsState,
                    searchQuery = teamSearchQuery,
                    favoriteTeamKeys = favoriteTeamKeys,
                    onSelectSport = viewModel::selectSport,
                    onSearchQueryChange = viewModel::updateTeamSearchQuery,
                    onToggleFavorite = viewModel::toggleFavoriteTeam,
                    onTeamClick = viewModel::openTeamSchedule,
                    onRetry = viewModel::refreshTeams,
                )
            }

            MainTab.FOLLOWING -> {
                FollowingScreen(
                    followingState = followingState,
                    onTeamClick = viewModel::openTeamSchedule,
                    onUnfollowKey = viewModel::toggleFavoriteKey,
                    onBrowseTeams = { viewModel.selectTab(MainTab.TEAMS) },
                    onRefresh = viewModel::refreshFollowing,
                )
            }
        }
    }
}
