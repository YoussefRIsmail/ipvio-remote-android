package com.ipvio.remote.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ipvio.remote.data.AppLang
import com.ipvio.remote.data.ThemeMode
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.i18n.S

@Composable
fun SettingsScreen(
    state: UiState,
    s: S,
    onSetTheme: (ThemeMode) -> Unit,
    onSetAppLang: (AppLang) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onOpenConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onLoadCategories: (String) -> Unit,
    onToggleCatHide: (String, Boolean) -> Unit,
    onToggleCatFav: (String) -> Unit,
    onMoveCat: (String, String) -> Unit,
    onSetParental: (Boolean, String) -> Unit,
    onSetTvLang: (String) -> Unit
) {
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var showParentalPinDialog by remember { mutableStateOf(false) }
    var showTvLangDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(s.navSettings, style = MaterialTheme.typography.headlineSmall)
        }

        // Connection Status Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (state.isConnected) Icons.Rounded.Tv else Icons.Rounded.TvOff,
                        contentDescription = null,
                        tint = if (state.isConnected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (state.isConnected) state.connectedTv?.name ?: "IPVIO TV" else s.disconnected,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (state.isConnected && state.connectedTv != null) {
                            Text(state.connectedTv.baseUrl, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (state.isConnected) {
                        TextButton(onClick = onDisconnect) { Text(s.disconnect, color = MaterialTheme.colorScheme.error) }
                    } else {
                        Button(onClick = onOpenConnect, shape = RoundedCornerShape(12.dp)) { Text(s.connect) }
                    }
                }
            }
        }

        // Themes Selector
        item {
            SectionCard(title = s.appearance) {
                val themes = listOf(
                    ThemeMode.CINEMA_MIDNIGHT to s.themeCinema,
                    ThemeMode.AMOLED_BLACK to s.themeAmoled,
                    ThemeMode.EMERALD_PULSE to s.themeEmerald,
                    ThemeMode.CLEAN_DAYLIGHT to s.themeDaylight
                )
                themes.forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetTheme(mode) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = state.themeMode == mode, onClick = { onSetTheme(mode) })
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        // App Language Selector
        item {
            SectionCard(title = s.appLanguage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AppLang.entries.take(3).forEach { lang ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSetAppLang(lang) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = state.appLang == lang, onClick = { onSetAppLang(lang) })
                                Text(lang.nativeName, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AppLang.entries.drop(3).forEach { lang ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSetAppLang(lang) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = state.appLang == lang, onClick = { onSetAppLang(lang) })
                                Text(lang.nativeName, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        // Remote Experience Toggles
        item {
            SectionCard(title = s.navRemote) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.hapticsLabel, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = state.hapticsEnabled, onCheckedChange = onSetHaptics)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.keepScreenOn, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = state.keepScreenOn, onCheckedChange = onSetKeepScreenOn)
                }
            }
        }

        // TV-specific Settings (shown when connected)
        if (state.isConnected) {
            item {
                SectionCard(title = "IPVIO TV") {
                    ListItem(
                        headlineContent = { Text(s.categoriesManager) },
                        leadingContent = { Icon(Icons.Rounded.Category, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onLoadCategories("live")
                            showCategoriesDialog = true
                        }
                    )
                    ListItem(
                        headlineContent = { Text(s.tvLanguage) },
                        supportingContent = {
                            val label = state.tvLanguages.firstOrNull { it.code == state.tvLangCurrent }?.name ?: state.tvLangCurrent
                            if (label.isNotBlank()) Text(label)
                        },
                        leadingContent = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                        modifier = Modifier.clickable { showTvLangDialog = true }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(s.hideAdult, style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = state.parentalState.hideAdult,
                            onCheckedChange = { hide ->
                                if (!hide && state.parentalState.pinSet) {
                                    showParentalPinDialog = true
                                } else {
                                    onSetParental(hide, "")
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCategoriesDialog) {
        AlertDialog(
            onDismissRequest = { showCategoriesDialog = false },
            title = { Text(s.categoriesManager) },
            text = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("live" to s.tabLive, "movie" to s.tabMovies, "series" to s.tabSeries).forEach { (area, label) ->
                            FilterChip(
                                selected = state.managedCatArea == area,
                                onClick = { onLoadCategories(area) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.managedCategories, key = { "${it.isGenre}_${it.group}" }) { cat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    cat.label.ifBlank { cat.group },
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (!cat.isGenre && state.managedCatArea == "live") {
                                    IconButton(onClick = { onToggleCatFav(cat.group) }) {
                                        Icon(
                                            if (cat.fav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = null,
                                            tint = if (cat.fav) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onMoveCat(cat.group, "up") }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null)
                                }
                                IconButton(onClick = { onToggleCatHide(cat.group, !cat.hidden) }) {
                                    Icon(
                                        if (cat.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCategoriesDialog = false }) { Text(s.close) } }
        )
    }

    if (showParentalPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showParentalPinDialog = false },
            title = { Text(s.parentalControl) },
            text = {
                OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("PIN") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = { onSetParental(false, pin); showParentalPinDialog = false }) { Text(s.ok) }
            },
            dismissButton = { TextButton(onClick = { showParentalPinDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showTvLangDialog) {
        AlertDialog(
            onDismissRequest = { showTvLangDialog = false },
            title = { Text(s.tvLanguage) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(state.tvLanguages, key = { it.code }) { l ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetTvLang(l.code)
                                    showTvLangDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = l.code == state.tvLangCurrent, onClick = {
                                onSetTvLang(l.code)
                                showTvLangDialog = false
                            })
                            Text(l.name)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTvLangDialog = false }) { Text(s.close) } }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}
