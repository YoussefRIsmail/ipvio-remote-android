package com.ipvio.remote.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.components.BouncyCard
import com.ipvio.remote.ui.components.GlassPanel
import com.ipvio.remote.ui.components.SwipeTouchpad
import com.ipvio.remote.ui.i18n.S

@Composable
fun RemoteScreen(
    state: UiState,
    s: S,
    onKey: (String) -> Unit,
    onControl: (String, String) -> Unit,
    onToggleTouchpad: (Boolean) -> Unit,
    onVoiceQuery: (String) -> Unit,
    onSetSleepTimer: (Int) -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var showTimerDialog by remember { mutableStateOf(false) }

    fun tapKey(k: String) {
        if (k == "ok" || k == "back") com.ipvio.remote.ui.components.Haptics.strong(ctx, state.hapticsEnabled)
        else com.ipvio.remote.ui.components.Haptics.tap(ctx, state.hapticsEnabled)
        onKey(k)
    }

    fun tapCtl(cmd: String, v: String = "") {
        com.ipvio.remote.ui.components.Haptics.strong(ctx, state.hapticsEnabled)
        onControl(cmd, v)
    }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { text ->
                if (text.isNotBlank()) onVoiceQuery(text)
            }
        }
    }

    val navPane: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Mode Switcher: D-Pad / Touchpad (Apple TV style)
            GlassPanel(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to s.dpadMode, true to s.touchpadMode).forEach { (isTouch, label) ->
                        val active = state.touchpadMode == isTouch
                        BouncyCard(
                            onClick = { onToggleTouchpad(isTouch) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            borderColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else Color.Transparent
                        ) {
                            Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (isTouch) Icons.Rounded.TouchApp else Icons.Rounded.Gamepad,
                                    contentDescription = label,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            AnimatedContent(targetState = state.touchpadMode, label = "pad_switch") { touchMode ->
                if (touchMode) {
                    SwipeTouchpad(
                        hint = s.touchpadHint,
                        onDirection = { tapKey(it) },
                        onTapOk = { tapKey("ok") },
                        onLongPressBack = { tapKey("back") }
                    )
                } else {
                    TactileDPad(okLabel = s.ok, onKey = { tapKey(it) })
                }
            }
        }
    }

    val controlsPane: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            // Voice, Sleep, Mute
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPill(Icons.Rounded.Mic, s.voiceSearch, Modifier.weight(1f)) {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    }
                    runCatching { voiceLauncher.launch(intent) }
                }
                ActionPill(
                    Icons.Rounded.Bedtime,
                    if (state.sleepMinutesLeft > 0) "${state.sleepMinutesLeft}${s.minutes}" else s.sleepTimer,
                    Modifier.weight(1f),
                    active = state.sleepMinutesLeft > 0
                ) { showTimerDialog = true }
                ActionPill(Icons.Rounded.VolumeOff, s.mute, Modifier.weight(0.9f)) { tapKey("mute") }
            }

            // Back / Play-Pause / Stop
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TransportBtn(Icons.Rounded.ArrowBack, s.back, Modifier.weight(1f)) { tapKey("back") }
                TransportBtn(
                    if (state.playerState.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (state.playerState.playing) "Pause" else "Play",
                    Modifier.weight(1.3f),
                    highlighted = true
                ) { if (state.playerState.active) tapCtl("pause") else tapKey("playpause") }
                TransportBtn(Icons.Rounded.Stop, "Stop", Modifier.weight(1f)) { tapCtl("stop") }
            }

            // Skip -30 / -10 / +10 / +30
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("-30" to "-30s", "-10" to "-10s", "10" to "+10s", "30" to "+30s").forEach { (v, label) ->
                    BouncyCard(
                        onClick = { tapCtl("skip", v) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
            }

            // Volume & Channel Rockers
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RockerPill(s.volume, Icons.Rounded.VolumeUp, Icons.Rounded.VolumeDown, { tapCtl("vol", "1") }, { tapCtl("vol", "-1") }, Modifier.weight(1f))
                RockerPill(s.channel, Icons.Rounded.KeyboardArrowUp, Icons.Rounded.KeyboardArrowDown, { tapKey("chup") }, { tapKey("chdown") }, Modifier.weight(1f))
            }

            // Quick TV Area Shortcuts
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple("live", Icons.Rounded.LiveTv, s.quickLive),
                    Triple("guide", Icons.Rounded.CalendarViewDay, s.quickGuide),
                    Triple("movies", Icons.Rounded.Movie, s.quickMovies),
                    Triple("series", Icons.Rounded.Tv, s.quickSeries),
                    Triple("sport", Icons.Rounded.SportsSoccer, s.quickSports)
                ).forEach { (k, icon, label) ->
                    BouncyCard(onClick = { tapKey(k) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.height(3.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Tactile Color Keys
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    "red" to Color(0xFFEF4444),
                    "green" to Color(0xFF22C55E),
                    "yellow" to Color(0xFFEAB308),
                    "blue" to Color(0xFF3B82F6)
                ).forEach { (k, c) ->
                    BouncyCard(
                        onClick = { tapKey(k) },
                        modifier = Modifier.weight(1f).height(18.dp),
                        shape = RoundedCornerShape(9.dp),
                        containerColor = c,
                        borderColor = c.copy(alpha = 0.7f)
                    ) {}
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) { navPane() }
                Box(modifier = Modifier.weight(1.1f)) { controlsPane() }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                navPane()
                controlsPane()
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    if (showTimerDialog) {
        AlertDialog(
            onDismissRequest = { showTimerDialog = false },
            title = { Text(s.sleepTimer) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 15, 30, 60, 90).forEach { mins ->
                        TextButton(
                            onClick = { onSetSleepTimer(mins); showTimerDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (mins == 0) s.timerOff else "$mins ${s.minutes}",
                                fontWeight = if (state.sleepMinutesLeft == mins) FontWeight.Bold else FontWeight.Normal,
                                color = if (state.sleepMinutesLeft == mins) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTimerDialog = false }) { Text(s.close) } }
        )
    }
}

@Composable
private fun TactileDPad(okLabel: String, onKey: (String) -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    var lastDir by remember { mutableStateOf("") }
    var flashTick by remember { mutableIntStateOf(0) }
    val glowAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (flashTick > 0) 0.55f else 0f,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "dpad_glow"
    )
    LaunchedEffect(flashTick) {
        if (flashTick > 0) {
            kotlinx.coroutines.delay(140)
            flashTick = 0
        }
    }

    fun press(dir: String) {
        lastDir = dir
        flashTick++
        onKey(dir)
    }

    Box(
        modifier = Modifier
            .size(220.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface)
                )
            )
            .border(
                2.dp,
                Brush.linearGradient(
                    listOf(
                        primary.copy(alpha = 0.5f + glowAlpha * 0.4f),
                        secondary.copy(alpha = 0.25f + glowAlpha * 0.5f)
                    )
                ),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = { press("up") }, modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).size(66.dp)) {
            Icon(
                Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Up",
                tint = if (lastDir == "up" && flashTick > 0) secondary else LocalContentColor.current,
                modifier = Modifier.size(42.dp)
            )
        }
        IconButton(onClick = { press("down") }, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).size(66.dp)) {
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Down",
                tint = if (lastDir == "down" && flashTick > 0) secondary else LocalContentColor.current,
                modifier = Modifier.size(42.dp)
            )
        }
        IconButton(onClick = { press("left") }, modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp).size(66.dp)) {
            Icon(
                Icons.Rounded.KeyboardArrowLeft,
                contentDescription = "Left",
                tint = if (lastDir == "left" && flashTick > 0) secondary else LocalContentColor.current,
                modifier = Modifier.size(42.dp)
            )
        }
        IconButton(onClick = { press("right") }, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(66.dp)) {
            Icon(
                Icons.Rounded.KeyboardArrowRight,
                contentDescription = "Right",
                tint = if (lastDir == "right" && flashTick > 0) secondary else LocalContentColor.current,
                modifier = Modifier.size(42.dp)
            )
        }

        // Raised luminous OK Dome
        BouncyCard(
            onClick = { press("ok") },
            modifier = Modifier.size(94.dp),
            shape = CircleShape,
            containerColor = primary,
            borderColor = Color.White.copy(alpha = 0.45f)
        ) {
            Text(okLabel, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ActionPill(icon: ImageVector, label: String, modifier: Modifier = Modifier, active: Boolean = false, onClick: () -> Unit) {
    BouncyCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    ) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TransportBtn(icon: ImageVector, label: String, modifier: Modifier = Modifier, highlighted: Boolean = false, onClick: () -> Unit) {
    BouncyCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        containerColor = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        borderColor = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun RockerPill(title: String, topIcon: ImageVector, bottomIcon: ImageVector, onTop: () -> Unit, onBottom: () -> Unit, modifier: Modifier = Modifier) {
    GlassPanel(shape = RoundedCornerShape(22.dp), modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onBottom) { Icon(bottomIcon, contentDescription = null) }
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick = onTop) { Icon(topIcon, contentDescription = null) }
        }
    }
}
