package com.ipvio.remote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
    var mode by remember { mutableIntStateOf(0) } // 0 Search, 1 Continue, 2 Favs, 3 Live, 4 Movies, 5 Series, 6 EPG

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Search Input
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text(s.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.searchQuery.isNotBlank()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = null)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                if (mode == 6) onSearchEpg(state.searchQuery, false)
                else {
                    mode = 0
                    onSearch(state.searchQuery)
                }
            }),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to s.tabAll,
                1 to s.tabResume,
                2 to s.tabFavs,
                3 to s.tabLive,
                4 to s.tabMovies,
                5 to s.tabSeries,
                6 to s.tabEpg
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
            EmptyStateCard(Icons.Rounded.CloudOff, s.notConnectedBanner)
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (mode) {
                    0 -> {
                        if (state.searchMovies.isNotEmpty()) {
                            item { SectionHeader(s.tabMovies) }
                            items(state.searchMovies, key = { "sm_${it.id}" }) { item ->
                                MediaRow(item = item, onClick = { onOpenDetail(item.id, "m") })
                            }
                        }
                        if (state.searchSeries.isNotEmpty()) {
                            item { SectionHeader(s.tabSeries) }
                            items(state.searchSeries, key = { "ss_${it.id}" }) { item ->
                                MediaRow(item = item, onClick = { onOpenDetail(item.id, "s") })
                            }
                        }
                        if (state.searchLive.isNotEmpty()) {
                            item { SectionHeader(s.tabLive) }
                            items(state.searchLive, key = { "sl_${it.id}" }) { item ->
                                MediaRow(item = item, onClick = { onPlay(item.id, 0, 0) }, onFav = { onToggleFav(item.id) })
                            }
                        }
                        if (state.searchMovies.isEmpty() && state.searchSeries.isEmpty() && state.searchLive.isEmpty() && !state.browseLoading) {
                            item { EmptyStateCard(Icons.Rounded.Search, s.searchHint) }
                        }
                    }
                    1 -> {
                        if (state.resumeItems.isEmpty()) {
                            item { EmptyStateCard(Icons.Rounded.History, s.emptyList) }
                        } else {
                            items(state.resumeItems, key = { "r_${it.id}" }) { r ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPlay(r.id, r.season, r.episode) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        PosterThumb(r.poster)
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
                    }
                    2 -> {
                        if (state.favItems.isEmpty()) {
                            item { EmptyStateCard(Icons.Rounded.FavoriteBorder, s.emptyList) }
                        } else {
                            items(state.favItems, key = { "f_${it.id}" }) { item ->
                                MediaRow(item = item, onClick = { onPlay(item.id, 0, 0) }, onFav = { onToggleFav(item.id) })
                            }
                        }
                    }
                    3, 4, 5 -> {
                        val kind = when (mode) { 3 -> "l"; 4 -> "m"; else -> "s" }
                        if (state.browseSelectedGroup == null) {
                            items(state.browseCategories, key = { "cat_${it.group}" }) { cat ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenGroup(kind, cat.group) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat.group, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${cat.count}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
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
                            items(state.browseItems, key = { "bi_${it.id}" }) { item ->
                                MediaRow(
                                    item = item,
                                    onClick = { if (kind == "l") onPlay(item.id, 0, 0) else onOpenDetail(item.id, kind) },
                                    onFav = if (kind == "l") ({ onToggleFav(item.id) }) else null
                                )
                            }
                            if (state.browseNextCursor != null) {
                                item {
                                    OutlinedButton(
                                        onClick = { onLoadMore(kind) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("+") }
                                }
                            }
                        }
                    }
                    6 -> {
                        if (state.progHits.isEmpty()) {
                            item { EmptyStateCard(Icons.Rounded.CalendarViewDay, s.searchHint) }
                        } else {
                            items(state.progHits, key = { "pg_${it.channelId}_${it.start}" }) { p ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPlay(p.channelId, 0, 0) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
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

    // Detail & Episodes Dialog
    state.selectedInfo?.let { info ->
        AlertDialog(
            onDismissRequest = onCloseDetail,
            title = { Text(info.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (info.year > 0) Text("${info.year}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            if (info.rating > 0) Text("★ ${info.rating}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            if (info.runtime > 0) Text("${info.runtime}m", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (info.overview.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(info.overview, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (info.kind == "s" && state.selectedEpisodes.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(s.episodes, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        items(state.selectedEpisodes.take(100), key = { "${it.season}_${it.num}" }) { ep ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPlay(info.id, ep.season, ep.num)
                                        onCloseDetail()
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "S${ep.season}E${ep.num} • ${ep.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onPlay(info.id, info.season, info.ep)
                    onCloseDetail()
                }) {
                    Text(s.playOnTv)
                }
            },
            dismissButton = {
                TextButton(onClick = onCloseDetail) { Text(s.close) }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun MediaRow(item: MediaItem, onClick: () -> Unit, onFav: (() -> Unit)? = null) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PosterThumb(item.poster)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = buildList {
                    if (item.year > 0) add("${item.year}")
                    if (item.rating > 0) add("★ ${item.rating}")
                    if (item.quality.isNotBlank()) add(item.quality)
                    if (item.group.isNotBlank()) add(item.group)
                }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (item.nowPlaying.isNotBlank()) {
                    Text("▶ ${item.nowPlaying}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onFav != null) {
                IconButton(onClick = onFav) {
                    Icon(
                        imageVector = if (item.isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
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
private fun PosterThumb(url: String) {
    if (url.isNotBlank()) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 48.dp, height = 64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
