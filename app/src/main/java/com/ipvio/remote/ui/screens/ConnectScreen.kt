package com.ipvio.remote.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ipvio.remote.data.DiscoveredTv
import com.ipvio.remote.data.TvDevice
import com.ipvio.remote.network.IpvioScanner
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.i18n.S

@Composable
fun ConnectScreen(
    state: UiState,
    s: S,
    onScan: () -> Unit,
    onConnect: (host: String, port: Int, code: String) -> Unit,
    onRemoveSaved: (String) -> Unit,
    onClose: (() -> Unit)? = null
) {
    var selectedTarget by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var manualInput by remember { mutableStateOf("") }
    var showManual by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(s.appTitle, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(4.dp))
                Text(s.connectSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = s.close)
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Radar Scanner Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RadarIndicator(scanning = state.isScanning)
                Spacer(Modifier.height(12.dp))
                if (state.isScanning) {
                    Text(
                        "${s.scanning} ${(state.scanProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { state.scanProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                } else {
                    Button(
                        onClick = onScan,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.WifiFind, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.scanNow, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Auth error or lockout banner
        if (state.authErrorMsg != null || state.lockoutSec > 0) {
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(10.dp))
                    val text = when {
                        state.lockoutSec > 0 -> "${s.lockedPin} (${state.lockoutSec}s)"
                        state.authErrorMsg == "wrong" -> s.wrongPin
                        state.authErrorMsg == "locked" -> s.lockedPin
                        else -> state.authErrorMsg.orEmpty()
                    }
                    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.discoveredTvs.isNotEmpty()) {
                item {
                    Text(s.discoveredDevices, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                items(state.discoveredTvs, key = { "disc_${it.id}" }) { tv ->
                    DiscoveredTvRow(tv = tv, onClick = {
                        selectedTarget = tv.host to tv.port
                        pinInput = state.savedTvs.firstOrNull { it.id == tv.id }?.code.orEmpty()
                    })
                }
            }

            if (state.savedTvs.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(s.savedDevices, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(state.savedTvs, key = { "saved_${it.id}" }) { tv ->
                    SavedTvRow(
                        tv = tv,
                        isCurrent = state.isConnected && state.connectedTv?.id == tv.id,
                        connectedLabel = s.connected,
                        onConnect = {
                            if (tv.code.length == 4) onConnect(tv.host, tv.port, tv.code)
                            else {
                                selectedTarget = tv.host to tv.port
                                pinInput = tv.code
                            }
                        },
                        onDelete = { onRemoveSaved(tv.id) }
                    )
                }
            }

            if (!state.isScanning && state.discoveredTvs.isEmpty() && state.savedTvs.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.TvOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(s.noDevicesFound, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Manual / Paste URL card
            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showManual = !showManual },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.manualConnect)
                }
                if (showManual) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = manualInput,
                                onValueChange = { manualInput = it },
                                label = { Text(s.urlOrIpHint) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text(s.codeLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val parsed = IpvioScanner.parseUrl(manualInput) ?: return@Button
                                    val code = pinInput.ifBlank { parsed.code }
                                    if (code.length == 4) onConnect(parsed.host, parsed.port, code)
                                },
                                enabled = manualInput.isNotBlank() && state.lockoutSec == 0 && !state.isConnecting,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(s.connect, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    // PIN entry dialog when tapping a discovered TV
    selectedTarget?.let { (host, port) ->
        AlertDialog(
            onDismissRequest = { selectedTarget = null },
            title = { Text("$host:$port") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.enterPinPrompt, style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(s.codeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConnect(host, port, pinInput)
                        selectedTarget = null
                    },
                    enabled = pinInput.length == 4 && state.lockoutSec == 0
                ) {
                    Text(s.connect)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedTarget = null }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun RadarIndicator(scanning: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier.size(110.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            drawCircle(
                color = primary.copy(alpha = if (scanning) (1f - pulse) * 0.45f else 0.14f),
                radius = radius * (if (scanning) pulse else 0.9f),
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = primary.copy(alpha = 0.2f),
                radius = radius * 0.65f,
                style = Stroke(width = 2f)
            )
        }
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (scanning) Icons.Rounded.Radar else Icons.Rounded.Tv,
                contentDescription = null,
                tint = if (scanning) secondary else primary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun DiscoveredTvRow(tv: DiscoveredTv, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("IPVIO Stream TV", style = MaterialTheme.typography.titleMedium)
                Text("${tv.host}:${tv.port}  •  ${tv.latencyMs}ms", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SavedTvRow(
    tv: TvDevice,
    isCurrent: Boolean,
    connectedLabel: String,
    onConnect: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onConnect),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.ConnectedTv,
                contentDescription = null,
                tint = if (isCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tv.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    buildString {
                        append("${tv.host}:${tv.port}")
                        if (isCurrent) append("  •  $connectedLabel")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
