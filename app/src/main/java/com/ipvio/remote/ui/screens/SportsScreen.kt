package com.ipvio.remote.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.components.BouncyCard
import com.ipvio.remote.ui.components.EmptyNotice
import com.ipvio.remote.ui.components.GlassPanel
import com.ipvio.remote.ui.components.PillBadge
import com.ipvio.remote.ui.components.PulsingDot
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
    var mode by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cols = if (maxWidth >= 600.dp) 2 else 1
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(s.navSports, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to s.sportsToday, 1 to s.sportsFavs, 2 to s.sportsPinned, 3 to s.sportsLeagues).forEach { (id, label) ->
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
                EmptyNotice(Icons.Rounded.CloudOff, s.notConnectedBanner)
            } else if (state.sportOff && mode != 3) {
                EmptyNotice(Icons.Rounded.SportsSoccer, s.sportsOff)
            } else if (mode == 3) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.selectedLeaguePath == null) {
                        items(state.sportLeagues, key = { it.path }) { lg ->
                            BouncyCard(onClick = { onLoadTeams(lg.path) }, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(lg.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                                }
                            }
                        }
                    } else {
                        items(state.sportTeams, key = { it.id }) { team ->
                            BouncyCard(onClick = { onToggleTeamFav(team.id) }, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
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
                EmptyNotice(Icons.Rounded.SportsSoccer, s.emptyList)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.sportGames, key = { it.key }) { g ->
                        GlassPanel(accentBorder = g.state == 1, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(g.league, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (g.state == 1) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            PulsingDot(color = MaterialTheme.colorScheme.error, size = 7.dp)
                                            Spacer(Modifier.width(4.dp))
                                            PillBadge(s.liveBadge, MaterialTheme.colorScheme.error.copy(alpha = 0.2f), MaterialTheme.colorScheme.error)
                                        }
                                    } else if (g.detail.isNotBlank()) {
                                        Text(g.detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                if (g.home.isNotBlank() || g.away.isNotBlank()) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(g.home, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${g.homeScore.ifBlank { "-" }} : ${g.awayScore.ifBlank { "-" }}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        Text(g.away, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                } else {
                                    Text(g.title, style = MaterialTheme.typography.titleMedium)
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (g.watchable) {
                                        Button(onClick = { onWatchGame(g.key) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(s.sportsWatch)
                                        }
                                    }
                                    FilledTonalIconButton(onClick = { onPinGame(g.key) }) {
                                        Icon(
                                            if (g.pinned) Icons.Rounded.PushPin else Icons.Rounded.OutlinedFlag,
                                            contentDescription = null,
                                            tint = if (g.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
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
}
