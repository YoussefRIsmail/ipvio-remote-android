package com.ipvio.remote.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ipvio.remote.data.DiscoveredTv
import com.ipvio.remote.data.TvDevice
import com.ipvio.remote.network.IpvioScanner
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.components.BouncyCard
import com.ipvio.remote.ui.components.GlassPanel
import com.ipvio.remote.ui.components.PillBadge
import com.ipvio.remote.ui.components.PulsingDot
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isWide) 32.dp else 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.appTitle, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.height(2.dp))
                    Text(s.connectSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onClose != null) {
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = s.close) }
                }
            }

            Spacer(Modifier.height(16.dp))

            val radarContent: @Composable () -> Unit = {
                GlassPanel(accentBorder = state.isScanning, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedRadar(scanning = state.isScanning)
                        Spacer(Modifier.height(12.dp))
                        if (state.isScanning) {
                            Text(
                                "${s.scanning} ${(state.scanProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val netLabel = buildString {
                                if (state.scanSubnets.isNotEmpty()) append(state.scanSubnets.joinToString(", ") { "$it.x" })
                                if (state.scanTotal > 0) append(" • ${state.scanChecked}/${state.scanTotal}")
                                if (state.scanOpenPorts > 0) append(" • ${state.scanOpenPorts} open")
                            }
                            if (netLabel.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("\u2066$netLabel\u2069", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { state.scanProgress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                        } else {
                            if (state.scanSubnets.isNotEmpty()) {
                                Text(
                                    "\u2066${state.scanSubnets.joinToString(", ") { "$it.x:8765–8775" }}\u2069",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (state.discoveredTvs.isEmpty() && state.scanLastDiag.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "\u2066${state.scanLastDiag}\u2069",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            Button(
                                onClick = onScan,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.WifiFind, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(s.scanNow, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            val listContent: @Composable (Modifier) -> Unit = { mod ->
                LazyColumn(modifier = mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.authErrorMsg != null || state.lockoutSec > 0) {
                        item {
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.width(10.dp))
                                    val txt = when {
                                        state.lockoutSec > 0 -> "${s.lockedPin} (${state.lockoutSec}s)"
                                        state.authErrorMsg == "wrong" -> s.wrongPin
                                        state.authErrorMsg == "locked" -> s.lockedPin
                                        else -> state.authErrorMsg.orEmpty()
                                    }
                                    Text(txt, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    if (state.discoveredTvs.isNotEmpty()) {
                        item { Text(s.discoveredDevices, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                        items(state.discoveredTvs, key = { "d_${it.id}" }) { tv ->
                            DiscoveredTvCard(tv) {
                                selectedTarget = tv.host to tv.port
                                pinInput = state.savedTvs.firstOrNull { it.id == tv.id }?.code.orEmpty()
                            }
                        }
                    }

                    if (state.savedTvs.isNotEmpty()) {
                        item { Text(s.savedDevices, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        items(state.savedTvs, key = { "s_${it.id}" }) { tv ->
                            SavedTvCard(
                                tv = tv,
                                isCurrent = state.isConnected && state.connectedTv?.id == tv.id,
                                connectedLabel = s.connected,
                                onConnect = {
                                    if (tv.code.length == 4) onConnect(tv.host, tv.port, tv.code)
                                    else { selectedTarget = tv.host to tv.port; pinInput = tv.code }
                                },
                                onDelete = { onRemoveSaved(tv.id) }
                            )
                        }
                    }

                    if (!state.isScanning && state.discoveredTvs.isEmpty() && state.savedTvs.isEmpty()) {
                        item {
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.TvOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(34.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text(s.noDevicesFound, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    item {
                        OutlinedButton(onClick = { showManual = !showManual }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Rounded.Link, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(s.manualConnect)
                        }
                        if (showManual) {
                            Spacer(Modifier.height(10.dp))
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(value = manualInput, onValueChange = { manualInput = it }, label = { Text(s.urlOrIpHint) }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                                    ) { Text(s.connect, fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Box(modifier = Modifier.weight(0.9f)) { radarContent() }
                    listContent(Modifier.weight(1.3f))
                }
            } else {
                radarContent()
                Spacer(Modifier.height(14.dp))
                listContent(Modifier.weight(1f))
            }
        }
    }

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
                    onClick = { onConnect(host, port, pinInput); selectedTarget = null },
                    enabled = pinInput.length == 4 && state.lockoutSec == 0
                ) { Text(s.connect) }
            },
            dismissButton = { TextButton(onClick = { selectedTarget = null }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun AnimatedRadar(scanning: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val inf = rememberInfiniteTransition(label = "radar")
    val p1 by inf.animateFloat(0.2f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "p1")
    val p2 by inf.animateFloat(0.2f, 1f, infiniteRepeatable(tween(1600, delayMillis = 530, easing = LinearEasing)), label = "p2")
    val angle by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1900, easing = LinearEasing)), label = "sweep")

    Box(modifier = Modifier.size(134.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(color = primary.copy(alpha = 0.14f), radius = r * 0.94f, style = Stroke(2f))
            drawCircle(color = primary.copy(alpha = 0.18f), radius = r * 0.64f, style = Stroke(2f))
            if (scanning) {
                // Rotating sweep arc beam
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to secondary.copy(alpha = 0.0f),
                        0.75f to secondary.copy(alpha = 0.0f),
                        1f to secondary.copy(alpha = 0.55f)
                    ),
                    startAngle = angle,
                    sweepAngle = 72f,
                    useCenter = true
                )
                drawCircle(color = primary.copy(alpha = (1f - p1) * 0.65f), radius = r * p1, style = Stroke(3.5f))
                drawCircle(color = secondary.copy(alpha = (1f - p2) * 0.55f), radius = r * p2, style = Stroke(3f))
            }
        }
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (scanning) Icons.Rounded.Radar else Icons.Rounded.Tv,
                contentDescription = null,
                tint = if (scanning) secondary else primary,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun DiscoveredTvCard(tv: DiscoveredTv, onClick: () -> Unit) {
    BouncyCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            PulsingDot(color = MaterialTheme.colorScheme.secondary, size = 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("IPVIO Stream TV", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${tv.host}:${tv.port}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            PillBadge("${tv.latencyMs} ms", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun SavedTvCard(tv: TvDevice, isCurrent: Boolean, connectedLabel: String, onConnect: () -> Unit, onDelete: () -> Unit) {
    BouncyCard(
        onClick = onConnect,
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.ConnectedTv,
                contentDescription = null,
                tint = if (isCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tv.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    buildString { append("${tv.host}:${tv.port}"); if (isCurrent) append(" • $connectedLabel") },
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
