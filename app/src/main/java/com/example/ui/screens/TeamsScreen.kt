package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.model.CollegeSport
import com.example.model.TeamBrief
import com.example.ui.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.SportSelectorRow
import com.example.ui.components.TeamLogoBadge
import com.example.ui.components.parseTeamColorOrNull
import com.example.ui.theme.LocalVarsityColors

@Composable
fun TeamsScreen(
    selectedSport: CollegeSport,
    teamsState: UiState<List<TeamBrief>>,
    searchQuery: String,
    favoriteTeamKeys: Set<String>,
    onSelectSport: (CollegeSport) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleFavorite: (TeamBrief) -> Unit,
    onTeamClick: (TeamBrief) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allTeams = (teamsState as? UiState.Success)?.data.orEmpty()
    val filteredTeams = remember(allTeams, searchQuery, favoriteTeamKeys) {
        val q = searchQuery.trim()
        val matched = if (q.isEmpty()) {
            allTeams
        } else {
            allTeams.filter { team ->
                team.displayName.contains(q, ignoreCase = true) ||
                    team.abbreviation.contains(q, ignoreCase = true) ||
                    team.location.contains(q, ignoreCase = true) ||
                    team.nickname.contains(q, ignoreCase = true)
            }
        }
        matched.sortedWith(
            compareByDescending<TeamBrief> { it.favoriteKey in favoriteTeamKeys }
                .thenBy { it.displayName }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        // Screen Header
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.nav_teams).uppercase(),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (allTeams.isNotEmpty()) {
                    Text(
                        text = "${filteredTeams.size} schools",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("team_search_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_teams_hint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("clear_search_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.clear_search),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = LocalVarsityColors.current.cardBorder,
                ),
            )
        }

        SportSelectorRow(
            selectedSport = selectedSport,
            onSelectSport = onSelectSport,
        )

        Spacer(modifier = Modifier.height(12.dp))

        when (teamsState) {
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
                    message = teamsState.message,
                    onRetry = onRetry,
                )
            }

            is UiState.Success -> {
                if (filteredTeams.isEmpty()) {
                    EmptyStateView(
                        title = stringResource(R.string.empty_teams_title),
                        subtitle = stringResource(R.string.empty_teams_subtitle),
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWide = maxWidth >= 660.dp
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("teams_list"),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (isWide) {
                                val rows = filteredTeams.chunked(2)
                                items(rows, key = { it.first().favoriteKey }) { rowTeams ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        rowTeams.forEach { team ->
                                            TeamDirectoryCard(
                                                team = team,
                                                isFavorite = team.favoriteKey in favoriteTeamKeys,
                                                onToggleFavorite = { onToggleFavorite(team) },
                                                onClick = { onTeamClick(team) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        if (rowTeams.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(filteredTeams, key = { it.favoriteKey }) { team ->
                                    TeamDirectoryCard(
                                        team = team,
                                        isFavorite = team.favoriteKey in favoriteTeamKeys,
                                        onToggleFavorite = { onToggleFavorite(team) },
                                        onClick = { onTeamClick(team) },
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
private fun TeamDirectoryCard(
    team: TeamBrief,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val varsityColors = LocalVarsityColors.current
    val teamColor = remember(team.colorHex) { parseTeamColorOrNull(team.colorHex) }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("team_card_${team.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (isFavorite) varsityColors.rankGold.copy(alpha = 0.55f) else varsityColors.cardBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 0.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Subtle team color stripe
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(teamColor ?: MaterialTheme.colorScheme.primary),
            )
            Spacer(modifier = Modifier.width(12.dp))
            TeamLogoBadge(team = team, size = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = team.shortDisplayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (team.nickname.isNotBlank()) {
                        Text(
                            text = team.nickname,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Text(
                        text = team.abbreviation,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("star_team_${team.id}"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (isFavorite) {
                        stringResource(R.string.unfollow_team)
                    } else {
                        stringResource(R.string.follow_team)
                    },
                    tint = if (isFavorite) varsityColors.rankGold else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
