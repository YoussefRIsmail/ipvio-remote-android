package com.ipvio.remote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ipvio.remote.data.SportGame
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.i18n.S

@Composable
fun SportsScreen(
    state: UiState,
    s: S,
    onLoadView: (String) -> Unit,
    onPinGame: (String) -> Unit,
    onWatchGame: (String) -> Unit,
    onLoadLeagues: () -> Unit,
    onLoadTeams: (String) -> Unit,
    onToggleTeamFav: (String) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 today, 1 fav, 2 mine, 3 teams

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(s.navSports, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                0 to s.sportsToday,
                1 to s.sportsFavs,
                2 to s.sportsPinned,
                3 to s.sportsLeagues
            ).forEach { (id, label) ->
                FilterChip(
                    selected = mode == id,
                    onClick = {
                        mode = id
                        when (id) {
                            0 -> onLoadView("today")
                            1 -> onLoadView("fav")
                            2 -> onLoadView("mine")
                            3 -> onLoadLeagues()
                        }
                    },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (state.sportLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }

        if (!state.isConnected) {
            EmptyStateCard(Icons.Rounded.CloudOff, s.notConnectedBanner)
        } else if (state.sportOff && mode != 3) {
            EmptyStateCard(Icons.Rounded.SportsSoccer, s.sportsOff)
        } else if (mode == 3) {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.selectedLeaguePath == null) {
                    items(state.sportLeagues, key = { it.path }) { lg ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLoadTeams(lg.path) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(lg.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                } else {
                    items(state.sportTeams, key = { it.id }) { team ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTeamFav(team.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(team.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Icon(
                                    if (team.fav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = null,
                                    tint = if (team.fav) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else if (state.sportGames.isEmpty() && !state.sportLoading) {
            EmptyStateCard(Icons.Rounded.SportsSoccer, s.emptyList)
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.sportGames, key = { it.key }) { g ->
                    SportGameCard(
                        game = g,
                        liveLabel = s.liveBadge,
                        watchLabel = s.sportsWatch,
                        onPin = { onPinGame(g.key) },
                        onWatch = { onWatchGame(g.key) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SportGameCard(
    game: SportGame,
    liveLabel: String,
    watchLabel: String,
    onPin: () -> Unit,
    onWatch: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(game.league, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (game.state == 1) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(liveLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                } else if (game.detail.isNotBlank()) {
                    Text(game.detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }

            if (game.home.isNotBlank() || game.away.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(game.home, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${game.homeScore.ifBlank { "-" }} : ${game.awayScore.ifBlank { "-" }}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Text(game.away, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Text(game.title, style = MaterialTheme.typography.titleMedium)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (game.watchable) {
                    Button(
                        onClick = onWatch,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(watchLabel)
                    }
                }
                FilledTonalIconButton(onClick = onPin) {
                    Icon(
                        if (game.pinned) Icons.Rounded.PushPin else Icons.Rounded.OutlinedFlag,
                        contentDescription = null,
                        tint = if (game.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
