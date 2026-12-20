package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.SportsDateFormatter
import com.example.data.repository.SportsRepository
import com.example.model.CollegeSport
import com.example.model.Game
import com.example.model.GameDetail
import com.example.model.GameState
import com.example.model.ScheduleGame
import com.example.model.ScoreboardFilter
import com.example.model.TeamBrief
import com.example.model.TeamScheduleDetail
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String?) : UiState<Nothing>
}

enum class MainTab {
    SCORES,
    TEAMS,
    FOLLOWING,
}

sealed interface DetailOverlay {
    data class TeamSchedule(
        val sport: CollegeSport,
        val teamId: String,
        val fallbackTeam: TeamBrief?,
    ) : DetailOverlay

    data class GameCenter(
        val sport: CollegeSport,
        val eventId: String,
        val fallbackGame: Game?,
    ) : DetailOverlay
}

data class FollowingTeamCardModel(
    val sport: CollegeSport,
    val team: TeamBrief,
    val recordSummary: String?,
    val standingSummary: String?,
    val spotlightGame: ScheduleGame?,
    val spotlightLabel: String?,
)

class SportsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SportsRepository()
    private val preferences = UserPreferencesRepository(application.applicationContext)

    val selectedSport: StateFlow<CollegeSport> = preferences.selectedSport.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CollegeSport.NCAAM,
    )

    val isDarkTheme: StateFlow<Boolean> = preferences.isDarkTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true,
    )

    val favoriteTeamKeys: StateFlow<Set<String>> = preferences.favoriteTeamKeys.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptySet(),
    )

    private val _selectedTab = MutableStateFlow(MainTab.SCORES)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _overlayStack = MutableStateFlow<List<DetailOverlay>>(emptyList())
    val overlayStack: StateFlow<List<DetailOverlay>> = _overlayStack.asStateFlow()

    private val _selectedDayOffset = MutableStateFlow(0)
    val selectedDayOffset: StateFlow<Int> = _selectedDayOffset.asStateFlow()

    private val _selectedFilter = MutableStateFlow(ScoreboardFilter.ALL)
    val selectedFilter: StateFlow<ScoreboardFilter> = _selectedFilter.asStateFlow()

    private val _scoreboardState = MutableStateFlow<UiState<List<Game>>>(UiState.Loading)
    val scoreboardState: StateFlow<UiState<List<Game>>> = _scoreboardState.asStateFlow()

    private val _isRefreshingScoreboard = MutableStateFlow(false)
    val isRefreshingScoreboard: StateFlow<Boolean> = _isRefreshingScoreboard.asStateFlow()

    private val _lastUpdatedLabel = MutableStateFlow<String?>(null)
    val lastUpdatedLabel: StateFlow<String?> = _lastUpdatedLabel.asStateFlow()

    private val _teamsState = MutableStateFlow<UiState<List<TeamBrief>>>(UiState.Loading)
    val teamsState: StateFlow<UiState<List<TeamBrief>>> = _teamsState.asStateFlow()

    private val _teamSearchQuery = MutableStateFlow("")
    val teamSearchQuery: StateFlow<String> = _teamSearchQuery.asStateFlow()

    private val _followingState = MutableStateFlow<UiState<List<FollowingTeamCardModel>>>(UiState.Success(emptyList()))
    val followingState: StateFlow<UiState<List<FollowingTeamCardModel>>> = _followingState.asStateFlow()

    private val _teamScheduleState = MutableStateFlow<UiState<TeamScheduleDetail>>(UiState.Loading)
    val teamScheduleState: StateFlow<UiState<TeamScheduleDetail>> = _teamScheduleState.asStateFlow()

    private val _gameDetailState = MutableStateFlow<UiState<GameDetail>>(UiState.Loading)
    val gameDetailState: StateFlow<UiState<GameDetail>> = _gameDetailState.asStateFlow()

    private var scoreboardJob: Job? = null
    private var teamsJob: Job? = null
    private var followingJob: Job? = null
    private var detailJob: Job? = null

    init {
        observeScoreboardInputs()
        observeTeamsInputs()
        observeFavoriteChanges()
        startLivePollingLoop()
    }

    private fun observeScoreboardInputs() {
        viewModelScope.launch {
            combine(selectedSport, _selectedDayOffset) { sport, offset -> sport to offset }
                .distinctUntilChanged()
                .collect { (sport, offset) ->
                    loadScoreboard(sport = sport, dayOffset = offset, silent = false)
                }
        }
    }

    private fun observeTeamsInputs() {
        viewModelScope.launch {
            selectedSport
                .collect { sport ->
                    loadTeams(sport = sport, forceRefresh = false)
                }
        }
    }

    private fun observeFavoriteChanges() {
        viewModelScope.launch {
            favoriteTeamKeys
                .collect { keys ->
                    if (_selectedTab.value == MainTab.FOLLOWING || keys.isEmpty()) {
                        loadFollowingSummaries(keys)
                    }
                }
        }
    }

    private fun startLivePollingLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                val topOverlay = _overlayStack.value.lastOrNull()
                when (topOverlay) {
                    is DetailOverlay.GameCenter -> {
                        val currentDetail = (_gameDetailState.value as? UiState.Success)?.data
                        if (currentDetail == null || currentDetail.game.state == GameState.LIVE) {
                            loadGameDetail(
                                sport = topOverlay.sport,
                                eventId = topOverlay.eventId,
                                fallbackGame = currentDetail?.game ?: topOverlay.fallbackGame,
                                silent = true,
                            )
                        }
                    }
                    null -> {
                        if (_selectedTab.value == MainTab.SCORES && _selectedDayOffset.value == 0) {
                            loadScoreboard(
                                sport = selectedSport.value,
                                dayOffset = 0,
                                silent = true,
                            )
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        if (tab == MainTab.FOLLOWING) {
            viewModelScope.launch {
                val keys = preferences.favoriteTeamKeys.first()
                loadFollowingSummaries(keys)
            }
        }
    }

    fun selectSport(sport: CollegeSport) {
        viewModelScope.launch {
            preferences.setSelectedSport(sport)
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            preferences.setDarkTheme(!isDarkTheme.value)
        }
    }

    fun selectDayOffset(offset: Int) {
        _selectedDayOffset.value = offset.coerceIn(-14, 14)
    }

    fun shiftDay(delta: Int) {
        selectDayOffset(_selectedDayOffset.value + delta)
    }

    fun selectFilter(filter: ScoreboardFilter) {
        _selectedFilter.value = filter
    }

    fun updateTeamSearchQuery(query: String) {
        _teamSearchQuery.value = query
    }

    fun toggleFavoriteTeam(team: TeamBrief) {
        viewModelScope.launch {
            preferences.toggleFavoriteTeam(team.favoriteKey)
        }
    }

    fun toggleFavoriteKey(favoriteKey: String) {
        viewModelScope.launch {
            preferences.toggleFavoriteTeam(favoriteKey)
        }
    }

    fun refreshScoreboard() {
        loadScoreboard(
            sport = selectedSport.value,
            dayOffset = _selectedDayOffset.value,
            silent = _scoreboardState.value is UiState.Success,
        )
    }

    fun refreshTeams() {
        loadTeams(sport = selectedSport.value, forceRefresh = true)
    }

    fun refreshFollowing() {
        loadFollowingSummaries(favoriteTeamKeys.value)
    }

    fun openTeamSchedule(team: TeamBrief) {
        val destination = DetailOverlay.TeamSchedule(
            sport = team.sport,
            teamId = team.id,
            fallbackTeam = team,
        )
        _overlayStack.value = _overlayStack.value + destination
        loadTeamSchedule(team.sport, team.id, team)
    }

    fun openGameCenter(game: Game) {
        val destination = DetailOverlay.GameCenter(
            sport = game.sport,
            eventId = game.id,
            fallbackGame = game,
        )
        _overlayStack.value = _overlayStack.value + destination
        loadGameDetail(game.sport, game.id, game, silent = false)
    }

    fun openGameCenterById(sport: CollegeSport, eventId: String) {
        val destination = DetailOverlay.GameCenter(
            sport = sport,
            eventId = eventId,
            fallbackGame = null,
        )
        _overlayStack.value = _overlayStack.value + destination
        loadGameDetail(sport, eventId, null, silent = false)
    }

    fun refreshCurrentOverlay() {
        when (val top = _overlayStack.value.lastOrNull()) {
            is DetailOverlay.TeamSchedule -> {
                loadTeamSchedule(top.sport, top.teamId, top.fallbackTeam)
            }
            is DetailOverlay.GameCenter -> {
                val current = (_gameDetailState.value as? UiState.Success)?.data?.game ?: top.fallbackGame
                loadGameDetail(top.sport, top.eventId, current, silent = false)
            }
            null -> Unit
        }
    }

    fun popOverlay(): Boolean {
        val current = _overlayStack.value
        if (current.isEmpty()) return false
        val updated = current.dropLast(1)
        _overlayStack.value = updated
        when (val newTop = updated.lastOrNull()) {
            is DetailOverlay.TeamSchedule -> loadTeamSchedule(newTop.sport, newTop.teamId, newTop.fallbackTeam)
            is DetailOverlay.GameCenter -> loadGameDetail(newTop.sport, newTop.eventId, newTop.fallbackGame, silent = false)
            null -> Unit
        }
        return true
    }

    private fun loadScoreboard(sport: CollegeSport, dayOffset: Int, silent: Boolean) {
        scoreboardJob?.cancel()
        scoreboardJob = viewModelScope.launch {
            if (silent) {
                _isRefreshingScoreboard.value = true
            } else {
                _scoreboardState.value = UiState.Loading
            }
            val dateQuery = SportsDateFormatter.dateQueryForOffset(dayOffset)
            runCatching {
                repository.fetchScoreboard(sport = sport, dateQuery = dateQuery)
            }.onSuccess { games ->
                _scoreboardState.value = UiState.Success(games)
                _lastUpdatedLabel.value = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            }.onFailure { err ->
                if (!silent || _scoreboardState.value !is UiState.Success) {
                    _scoreboardState.value = UiState.Error(err.localizedMessage)
                }
            }
            _isRefreshingScoreboard.value = false
        }
    }

    private fun loadTeams(sport: CollegeSport, forceRefresh: Boolean) {
        teamsJob?.cancel()
        teamsJob = viewModelScope.launch {
            _teamsState.value = UiState.Loading
            runCatching {
                repository.fetchTeams(sport = sport, forceRefresh = forceRefresh)
            }.onSuccess { teams ->
                _teamsState.value = UiState.Success(teams)
            }.onFailure { err ->
                _teamsState.value = UiState.Error(err.localizedMessage)
            }
        }
    }

    private fun loadFollowingSummaries(keys: Set<String>) {
        followingJob?.cancel()
        if (keys.isEmpty()) {
            _followingState.value = UiState.Success(emptyList())
            return
        }
        followingJob = viewModelScope.launch {
            _followingState.value = UiState.Loading
            runCatching {
                val parsedPairs = keys.mapNotNull { CollegeSport.parseFavoriteKey(it) }
                coroutineScope {
                    parsedPairs.map { (sport, teamId) ->
                        async {
                            runCatching {
                                val schedule = repository.fetchTeamSchedule(sport, teamId)
                                val live = schedule.games.firstOrNull { it.state == GameState.LIVE }
                                val next = schedule.games.firstOrNull { it.state == GameState.UPCOMING }
                                val last = schedule.games.lastOrNull { it.state == GameState.FINAL }
                                val (spotlight, label) = when {
                                    live != null -> live to "LIVE NOW"
                                    next != null -> next to "NEXT GAME"
                                    last != null -> last to "LAST RESULT"
                                    else -> null to null
                                }
                                FollowingTeamCardModel(
                                    sport = sport,
                                    team = schedule.team,
                                    recordSummary = schedule.recordSummary,
                                    standingSummary = schedule.standingSummary,
                                    spotlightGame = spotlight,
                                    spotlightLabel = label,
                                )
                            }.getOrNull()
                        }
                    }.awaitAll().filterNotNull().sortedBy { it.team.displayName }
                }
            }.onSuccess { summaries ->
                _followingState.value = UiState.Success(summaries)
            }.onFailure { err ->
                _followingState.value = UiState.Error(err.localizedMessage)
            }
        }
    }

    private fun loadTeamSchedule(sport: CollegeSport, teamId: String, fallbackTeam: TeamBrief?) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _teamScheduleState.value = UiState.Loading
            runCatching {
                repository.fetchTeamSchedule(sport = sport, teamId = teamId, fallbackTeam = fallbackTeam)
            }.onSuccess { schedule ->
                _teamScheduleState.value = UiState.Success(schedule)
            }.onFailure { err ->
                _teamScheduleState.value = UiState.Error(err.localizedMessage)
            }
        }
    }

    private fun loadGameDetail(
        sport: CollegeSport,
        eventId: String,
        fallbackGame: Game?,
        silent: Boolean,
    ) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            if (!silent) {
                if (fallbackGame != null) {
                    _gameDetailState.value = UiState.Success(
                        GameDetail(
                            game = fallbackGame,
                            stats = emptyList(),
                            leaders = emptyList(),
                            attendance = null,
                        )
                    )
                } else {
                    _gameDetailState.value = UiState.Loading
                }
            }
            runCatching {
                repository.fetchGameDetail(sport = sport, eventId = eventId, fallbackGame = fallbackGame)
            }.onSuccess { detail ->
                _gameDetailState.value = UiState.Success(detail)
            }.onFailure { err ->
                if (fallbackGame == null && !silent) {
                    _gameDetailState.value = UiState.Error(err.localizedMessage)
                }
            }
        }
    }
}
