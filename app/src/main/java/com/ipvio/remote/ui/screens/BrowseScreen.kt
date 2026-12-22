package com.ipvio.remote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ipvio.remote.data.MediaItem
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.components.BouncyCard
import com.ipvio.remote.ui.components.EmptyNotice
import com.ipvio.remote.ui.components.GlassPanel
import com.ipvio.remote.ui.components.PillBadge
import com.ipvio.remote.ui.i18n.S

@Composable
fun BrowseScreen(
    state: UiState,
    s: S,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onSearchEpg: (String, Boolean) -> Unit,
    onRefreshResume: () -> Unit,
    onRefreshFavs: () -> Unit,
    onToggleFav: (String) -> Unit,
    onLoadCategories: (String) -> Unit,
    onOpenGroup: (String, String) -> Unit,
    onLoadMore: (String) -> Unit,
    onOpenDetail: (String, String) -> Unit,
    onCloseDetail: () -> Unit,
    onPlay: (String, Int, Int) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cols = if (maxWidth >= 600.dp) 2 else 1
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text(s.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotBlank()) {
                        IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Rounded.Clear, contentDescription = null) }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (mode == 6) onSearchEpg(state.searchQuery, false)
                    else { mode = 0; onSearch(state.searchQuery) }
                }),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to s.tabAll, 1 to s.tabResume, 2 to s.tabFavs,
                    3 to s.tabLive, 4 to s.tabMovies, 5 to s.tabSeries, 6 to s.tabEpg
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = mode == id,
                        onClick = {
                            mode = id
                            when (id) {
                                1 -> onRefreshResume()
                                2 -> onRefreshFavs()
                                3 -> onLoadCategories("l")
                                4 -> onLoadCategories("m")
                                5 -> onLoadCategories("s")
                                6 -> if (state.searchQuery.isNotBlank()) onSearchEpg(state.searchQuery, false)
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            if (state.browseLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
            }

            if (!state.isConnected) {
                EmptyNotice(Icons.Rounded.CloudOff, s.notConnectedBanner)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (mode) {
                        0 -> {
                            items(state.searchMovies, key = { "sm_${it.id}" }) { MediaCardV2(it, { onOpenDetail(it.id, "m") }) }
                            items(state.searchSeries, key = { "ss_${it.id}" }) { MediaCardV2(it, { onOpenDetail(it.id, "s") }) }
                            items(state.searchLive, key = { "sl_${it.id}" }) { MediaCardV2(it, { onPlay(it.id, 0, 0) }, { onToggleFav(it.id) }) }
                            if (state.searchMovies.isEmpty() && state.searchSeries.isEmpty() && state.searchLive.isEmpty() && !state.browseLoading) {
                                item { EmptyNotice(Icons.Rounded.Search, s.searchHint) }
                            }
                        }
                        1 -> {
                            if (state.resumeItems.isEmpty()) item { EmptyNotice(Icons.Rounded.History, s.emptyList) }
                            else items(state.resumeItems, key = { "r_${it.id}" }) { r ->
                                BouncyCard(onClick = { onPlay(r.id, r.season, r.episode) }, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        PosterImg(r.poster)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (r.kind == "s" && (r.season > 0 || r.episode > 0)) {
                                                Text("${s.season} ${r.season} • E${r.episode}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = { (r.pct / 100f).coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = s.playOnTv, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        2 -> {
                            if (state.favItems.isEmpty()) item { EmptyNotice(Icons.Rounded.FavoriteBorder, s.emptyList) }
                            else items(state.favItems, key = { "f_${it.id}" }) { MediaCardV2(it, { onPlay(it.id, 0, 0) }, { onToggleFav(it.id) }) }
                        }
                        3, 4, 5 -> {
                            val kind = when (mode) { 3 -> "l"; 4 -> "m"; else -> "s" }
                            if (state.browseSelectedGroup == null) {
                                items(state.browseCategories, key = { "c_${it.group}" }) { cat ->
                                    BouncyCard(onClick = { onOpenGroup(kind, cat.group) }, modifier = Modifier.fillMaxWidth()) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(cat.group, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            PillBadge("${cat.count}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            } else {
                                item {
                                    TextButton(onClick = { onLoadCategories(kind) }) {
                                        Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(state.browseSelectedGroup)
                                    }
                                }
                                items(state.browseItems, key = { "b_${it.id}" }) { item ->
                                    MediaCardV2(item, { if (kind == "l") onPlay(item.id, 0, 0) else onOpenDetail(item.id, kind) }, if (kind == "l") ({ onToggleFav(item.id) }) else null)
                                }
                                if (state.browseNextCursor != null) {
                                    item {
                                        OutlinedButton(onClick = { onLoadMore(kind) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("+") }
                                    }
                                }
                            }
                        }
                        6 -> {
                            if (state.progHits.isEmpty()) item { EmptyNotice(Icons.Rounded.CalendarViewDay, s.searchHint) }
                            else items(state.progHits, key = { "p_${it.channelId}_${it.start}" }) { p ->
                                BouncyCard(onClick = { onPlay(p.channelId, 0, 0) }, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(p.channelName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.selectedInfo?.let { info ->
        AlertDialog(
            onDismissRequest = onCloseDetail,
            title = { Text(info.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (info.year > 0) PillBadge("${info.year}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                            if (info.rating > 0) PillBadge("★ ${info.rating}", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
                            if (info.runtime > 0) PillBadge("${info.runtime}m", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (info.overview.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(info.overview, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (info.kind == "s" && state.selectedEpisodes.isNotEmpty()) {
                        item { Text(s.episodes, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                        items(state.selectedEpisodes.take(100), key = { "${it.season}_${it.num}" }) { ep ->
                            BouncyCard(
                                onClick = { onPlay(info.id, ep.season, ep.num); onCloseDetail() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("S${ep.season}E${ep.num} • ${ep.title}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { onPlay(info.id, info.season, info.ep); onCloseDetail() }) { Text(s.playOnTv) } },
            dismissButton = { TextButton(onClick = onCloseDetail) { Text(s.close) } }
        )
    }
}

@Composable
private fun MediaCardV2(item: MediaItem, onClick: () -> Unit, onFav: (() -> Unit)? = null) {
    BouncyCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PosterImg(item.poster)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (item.quality.isNotBlank()) PillBadge(item.quality, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                    if (item.rating > 0) PillBadge("★ ${item.rating}", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
                    if (item.year > 0) Text("${item.year}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (item.nowPlaying.isNotBlank()) {
                    Text("▶ ${item.nowPlaying}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onFav != null) {
                IconButton(onClick = onFav) {
                    Icon(
                        if (item.isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = if (item.isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun PosterImg(url: String) {
    if (url.isNotBlank()) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(width = 50.dp, height = 68.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        Box(
            modifier = Modifier.size(width = 50.dp, height = 68.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
