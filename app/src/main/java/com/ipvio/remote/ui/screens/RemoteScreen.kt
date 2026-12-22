package com.ipvio.remote.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.i18n.S

@Composable
fun RemoteScreen(
    state: UiState,
    s: S,
    onKey: (String) -> Unit,
    onControl: (String, String) -> Unit,
    onVoiceQuery: (String) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onOpenConnect: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showTimerDialog by remember { mutableStateOf(false) }

    fun tapKey(k: String) {
        if (state.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onKey(k)
    }

    fun tapCtl(cmd: String, v: String = "") {
        if (state.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onControl(cmd, v)
    }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = matches?.firstOrNull()
            if (!text.isNullOrBlank()) onVoiceQuery(text)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick Action Bar: Voice Search, Sleep Timer, Mute
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SmallActionPill(
                icon = Icons.Rounded.Mic,
                label = s.voiceSearch,
                modifier = Modifier.weight(1f),
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    }
                    runCatching { voiceLauncher.launch(intent) }
                }
            )
            SmallActionPill(
                icon = Icons.Rounded.Bedtime,
                label = if (state.sleepMinutesLeft > 0) "${state.sleepMinutesLeft}${s.minutes}" else s.sleepTimer,
                active = state.sleepMinutesLeft > 0,
                modifier = Modifier.weight(1f),
                onClick = { showTimerDialog = true }
            )
            SmallActionPill(
                icon = Icons.Rounded.VolumeOff,
                label = s.mute,
                modifier = Modifier.weight(0.75f),
                onClick = { tapKey("mute") }
            )
        }

        // Tactile D-Pad Controller
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.size(248.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                IconButton(
                    onClick = { tapKey("up") },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .size(64.dp)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Up", modifier = Modifier.size(38.dp))
                }
                IconButton(
                    onClick = { tapKey("down") },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .size(64.dp)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Down", modifier = Modifier.size(38.dp))
                }
                IconButton(
                    onClick = { tapKey("left") },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                        .size(64.dp)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Left", modifier = Modifier.size(38.dp))
                }
                IconButton(
                    onClick = { tapKey("right") },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp)
                        .size(64.dp)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Right", modifier = Modifier.size(38.dp))
                }

                // OK center button
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { tapKey("ok") },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        s.ok,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Back / Play-Pause / Stop Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RemoteRoundButton(
                icon = Icons.Rounded.ArrowBack,
                label = s.back,
                modifier = Modifier.weight(1f),
                onClick = { tapKey("back") }
            )
            RemoteRoundButton(
                icon = if (state.playerState.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                label = if (state.playerState.playing) "Pause" else "Play",
                highlighted = true,
                modifier = Modifier.weight(1.2f),
                onClick = {
                    if (state.playerState.active) tapCtl("pause") else tapKey("playpause")
                }
            )
            RemoteRoundButton(
                icon = Icons.Rounded.Stop,
                label = "Stop",
                modifier = Modifier.weight(1f),
                onClick = { tapCtl("stop") }
            )
        }

        // Skip -30 / -10 / +10 / +30
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("-30" to "-30s", "-10" to "-10s", "10" to "+10s", "30" to "+30s").forEach { (v, label) ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { tapCtl("skip", v) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Volume & Channel Rockers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RockerCard(
                title = s.volume,
                topIcon = Icons.Rounded.VolumeUp,
                bottomIcon = Icons.Rounded.VolumeDown,
                onTop = { tapCtl("vol", "1") },
                onBottom = { tapCtl("vol", "-1") },
                modifier = Modifier.weight(1f)
            )
            RockerCard(
                title = s.channel,
                topIcon = Icons.Rounded.KeyboardArrowUp,
                bottomIcon = Icons.Rounded.KeyboardArrowDown,
                onTop = { tapKey("chup") },
                onBottom = { tapKey("chdown") },
                modifier = Modifier.weight(1f)
            )
        }

        // Quick Area Shortcuts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple("live", Icons.Rounded.LiveTv, s.quickLive),
                Triple("guide", Icons.Rounded.CalendarViewDay, s.quickGuide),
                Triple("movies", Icons.Rounded.Movie, s.quickMovies),
                Triple("series", Icons.Rounded.Tv, s.quickSeries),
                Triple("sport", Icons.Rounded.SportsSoccer, s.quickSports)
            ).forEach { (k, icon, label) ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { tapKey(k) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Color Keys (Red / Green / Yellow / Blue)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(
                "red" to Color(0xFFEF4444),
                "green" to Color(0xFF22C55E),
                "yellow" to Color(0xFFEAB308),
                "blue" to Color(0xFF3B82F6)
            ).forEach { (key, color) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(color)
                        .clickable { tapKey(key) }
                )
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
                        val label = if (mins == 0) s.timerOff else "$mins ${s.minutes}"
                        TextButton(
                            onClick = {
                                onSetSleepTimer(mins)
                                showTimerDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                label,
                                fontWeight = if (state.sleepMinutesLeft == mins) FontWeight.Bold else FontWeight.Normal,
                                color = if (state.sleepMinutesLeft == mins) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimerDialog = false }) { Text(s.close) }
            }
        )
    }
}

@Composable
private fun SmallActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RemoteRoundButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun RockerCard(
    title: String,
    topIcon: ImageVector,
    bottomIcon: ImageVector,
    onTop: () -> Unit,
    onBottom: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBottom) { Icon(bottomIcon, contentDescription = null) }
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick = onTop) { Icon(topIcon, contentDescription = null) }
        }
    }
}
