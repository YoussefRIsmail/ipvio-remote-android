package com.ipvio.remote.ui.screens

import androidx.compose.foundation.background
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
import com.ipvio.remote.data.PlaylistItem
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.i18n.S

@Composable
fun PlaylistsScreen(
    state: UiState,
    s: S,
    onRefresh: () -> Unit,
    onUseNow: (Int) -> Unit,
    onPinPrimary: (PlaylistItem) -> Unit,
    onReturnToPrimary: () -> Unit,
    onBrowseContent: () -> Unit,
    onRename: (Int, String) -> Unit,
    onEditCreds: (Int, String, String, String) -> Unit,
    onDelete: (Int) -> Unit,
    onAddM3u: (String) -> Unit,
    onAddXtream: (String, String, String) -> Unit,
    onAddStalker: (String, String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistItem?>(null) }
    var credTarget by remember { mutableStateOf<PlaylistItem?>(null) }
    var deleteTarget by remember { mutableStateOf<PlaylistItem?>(null) }

    val activeItem = state.playlists.firstOrNull { it.activeOnTv }
    val primaryItem = state.playlists.firstOrNull {
        it.index == state.primaryPlaylistIndex || (state.primaryPlaylistHost.isNotBlank() && it.host == state.primaryPlaylistHost)
    }
    val canReturnToPrimary = primaryItem != null && activeItem != null && primaryItem.index != activeItem.index

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(s.playlistsTitle, style = MaterialTheme.typography.headlineSmall)
            Row {
                IconButton(onClick = onRefresh, enabled = state.isConnected) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                }
                FilledTonalIconButton(onClick = { showAddDialog = true }, enabled = state.isConnected) {
                    Icon(Icons.Rounded.Add, contentDescription = s.addPlaylist)
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            s.playlistHintNote,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (canReturnToPrimary) {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onReturnToPrimary,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("${s.returnToPrimary}: ${primaryItem!!.name}", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (state.playlistsLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
        }

        if (!state.isConnected) {
            EmptyStateCard(Icons.Rounded.CloudOff, s.notConnectedBanner)
        } else if (state.playlists.isEmpty() && !state.playlistsLoading) {
            EmptyStateCard(Icons.Rounded.PlaylistPlay, s.emptyList)
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.playlists, key = { "${it.index}_${it.host}" }) { pl ->
                    val isPrimary = primaryItem?.index == pl.index
                    PlaylistCard(
                        item = pl,
                        isPrimary = isPrimary,
                        s = s,
                        onUseNow = { onUseNow(pl.index) },
                        onPinPrimary = { onPinPrimary(pl) },
                        onBrowse = {
                            if (!pl.activeOnTv) onUseNow(pl.index)
                            onBrowseContent()
                        },
                        onRename = { renameTarget = pl },
                        onEditCreds = { credTarget = pl },
                        onDelete = { deleteTarget = pl }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddPlaylistDialog(
            s = s,
            onDismiss = { showAddDialog = false },
            onAddM3u = { onAddM3u(it); showAddDialog = false },
            onAddXtream = { h, u, p -> onAddXtream(h, u, p); showAddDialog = false },
            onAddStalker = { portal, mac -> onAddStalker(portal, mac); showAddDialog = false }
        )
    }

    renameTarget?.let { target ->
        var text by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(s.rename) },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = { onRename(target.index, text.trim()); renameTarget = null }, enabled = text.isNotBlank()) {
                    Text(s.save)
                }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(s.cancel) } }
        )
    }

    credTarget?.let { target ->
        var server by remember { mutableStateOf(target.server) }
        var user by remember { mutableStateOf(target.user) }
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { credTarget = null },
            title = { Text(s.editLogin) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = server, onValueChange = { server = it }, label = { Text(s.xtreamHost) }, singleLine = true)
                    OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text(s.username) }, singleLine = true)
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text(s.password) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { onEditCreds(target.index, server, user, pass); credTarget = null }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { credTarget = null }) { Text(s.cancel) } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(target.name) },
            text = { Text(s.confirmDeletePlaylist) },
            confirmButton = {
                Button(
                    onClick = { onDelete(target.index); deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun PlaylistCard(
    item: PlaylistItem,
    isPrimary: Boolean,
    s: S,
    onUseNow: () -> Unit,
    onPinPrimary: () -> Unit,
    onBrowse: () -> Unit,
    onRename: () -> Unit,
    onEditCreds: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (item.activeOnTv) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.PlaylistPlay,
                    contentDescription = null,
                    tint = if (item.activeOnTv) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (item.host.isNotBlank()) {
                        Text(item.host, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (item.isXtream) {
                    BadgeTag(label = "Xtream", container = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f), content = MaterialTheme.colorScheme.tertiary)
                }
            }

            // Status Badges
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.activeOnTv) {
                    BadgeTag(label = s.activeNowBadge, container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.secondary)
                }
                if (isPrimary) {
                    BadgeTag(label = "★ ${s.primaryBadge}", container = MaterialTheme.colorScheme.primaryContainer, content = MaterialTheme.colorScheme.primary)
                }
            }

            // Action Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (!item.activeOnTv) {
                    Button(
                        onClick = onUseNow,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(s.useNow, maxLines = 1)
                    }
                } else {
                    Button(
                        onClick = onBrowse,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(s.browseThis, maxLines = 1)
                    }
                }
                if (!isPrimary) {
                    FilledTonalButton(
                        onClick = onPinPrimary,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(s.setPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Secondary Management Icons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onRename) { Text(s.rename) }
                if (item.isXtream) {
                    TextButton(onClick = onEditCreds) { Text(s.editLogin) }
                }
                TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text(s.delete)
                }
            }
        }
    }
}

@Composable
private fun BadgeTag(label: String, container: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = content, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddPlaylistDialog(
    s: S,
    onDismiss: () -> Unit,
    onAddM3u: (String) -> Unit,
    onAddXtream: (String, String, String) -> Unit,
    onAddStalker: (String, String) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 M3U, 1 Xtream, 2 Stalker
    var m3uUrl by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var portal by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.addPlaylist) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("M3U") })
                    FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Xtream") })
                    FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("Stalker") })
                }
                when (mode) {
                    0 -> OutlinedTextField(value = m3uUrl, onValueChange = { m3uUrl = it }, label = { Text(s.m3uUrl) }, modifier = Modifier.fillMaxWidth())
                    1 -> {
                        OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text(s.xtreamHost) }, singleLine = true)
                        OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text(s.username) }, singleLine = true)
                        OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text(s.password) }, singleLine = true)
                    }
                    else -> {
                        OutlinedTextField(value = portal, onValueChange = { portal = it }, label = { Text(s.stalkerPortal) }, singleLine = true)
                        OutlinedTextField(value = mac, onValueChange = { mac = it }, label = { Text(s.macAddress) }, singleLine = true)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (mode) {
                        0 -> if (m3uUrl.isNotBlank()) onAddM3u(m3uUrl.trim())
                        1 -> if (host.isNotBlank() && user.isNotBlank()) onAddXtream(host.trim(), user.trim(), pass.trim())
                        else -> if (portal.isNotBlank() && mac.isNotBlank()) onAddStalker(portal.trim(), mac.trim())
                    }
                }
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun EmptyStateCard(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
