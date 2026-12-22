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
import com.ipvio.remote.data.PlaylistItem
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.components.EmptyNotice
import com.ipvio.remote.ui.components.GlassPanel
import com.ipvio.remote.ui.components.PillBadge
import com.ipvio.remote.ui.components.PulsingDot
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
    val canReturn = primaryItem != null && activeItem != null && primaryItem.index != activeItem.index

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cols = if (maxWidth >= 600.dp) 2 else 1
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(s.playlistsTitle, style = MaterialTheme.typography.headlineSmall)
                Row {
                    IconButton(onClick = onRefresh, enabled = state.isConnected) { Icon(Icons.Rounded.Refresh, contentDescription = null) }
                    FilledTonalIconButton(onClick = { showAddDialog = true }, enabled = state.isConnected) {
                        Icon(Icons.Rounded.Add, contentDescription = s.addPlaylist)
                    }
                }
            }
            Text(s.playlistHintNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (canReturn) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onReturnToPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${s.returnToPrimary}: ${primaryItem!!.name}", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(12.dp))
            if (state.playlistsLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
            }

            if (!state.isConnected) {
                EmptyNotice(Icons.Rounded.CloudOff, s.notConnectedBanner)
            } else if (state.playlists.isEmpty() && !state.playlistsLoading) {
                EmptyNotice(Icons.Rounded.PlaylistPlay, s.emptyList)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.playlists, key = { "${it.index}_${it.host}" }) { pl ->
                        val isPrimary = primaryItem?.index == pl.index
                        GlassPanel(accentBorder = pl.activeOnTv, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (pl.activeOnTv) {
                                        PulsingDot(color = MaterialTheme.colorScheme.secondary, size = 10.dp)
                                        Spacer(Modifier.width(8.dp))
                                    } else {
                                        Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (pl.host.isNotBlank()) {
                                            Text(pl.host, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (pl.isXtream) PillBadge("Xtream", MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f), MaterialTheme.colorScheme.tertiary)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (pl.activeOnTv) PillBadge(s.activeNowBadge, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
                                    if (isPrimary) PillBadge("★ ${s.primaryBadge}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { if (pl.activeOnTv) onBrowseContent() else onUseNow(pl.index) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) { Text(if (pl.activeOnTv) s.browseThis else s.useNow, maxLines = 1) }

                                    if (!isPrimary) {
                                        FilledTonalButton(
                                            onClick = { onPinPrimary(pl) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(vertical = 8.dp)
                                        ) { Text(s.setPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { renameTarget = pl }) { Text(s.rename) }
                                    if (pl.isXtream) TextButton(onClick = { credTarget = pl }) { Text(s.editLogin) }
                                    TextButton(
                                        onClick = { deleteTarget = pl },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) { Text(s.delete) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddPlaylistDialogV2(s, { showAddDialog = false }, { onAddM3u(it); showAddDialog = false }, { h, u, p -> onAddXtream(h, u, p); showAddDialog = false }, { pt, m -> onAddStalker(pt, m); showAddDialog = false })
    }
    renameTarget?.let { target ->
        var text by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(s.rename) },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(onClick = { onRename(target.index, text.trim()); renameTarget = null }, enabled = text.isNotBlank()) { Text(s.save) } },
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
            confirmButton = { Button(onClick = { onEditCreds(target.index, server, user, pass); credTarget = null }) { Text(s.save) } },
            dismissButton = { TextButton(onClick = { credTarget = null }) { Text(s.cancel) } }
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(target.name) },
            text = { Text(s.confirmDeletePlaylist) },
            confirmButton = {
                Button(onClick = { onDelete(target.index); deleteTarget = null }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun AddPlaylistDialogV2(
    s: S,
    onDismiss: () -> Unit,
    onAddM3u: (String) -> Unit,
    onAddXtream: (String, String, String) -> Unit,
    onAddStalker: (String, String) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }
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
            Button(onClick = {
                when (mode) {
                    0 -> if (m3uUrl.isNotBlank()) onAddM3u(m3uUrl.trim())
                    1 -> if (host.isNotBlank() && user.isNotBlank()) onAddXtream(host.trim(), user.trim(), pass.trim())
                    else -> if (portal.isNotBlank() && mac.isNotBlank()) onAddStalker(portal.trim(), mac.trim())
                }
            }) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
