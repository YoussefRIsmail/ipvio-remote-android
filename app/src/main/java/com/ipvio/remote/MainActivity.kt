package com.ipvio.remote

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ipvio.remote.ui.MainTab
import com.ipvio.remote.ui.MainViewModel
import com.ipvio.remote.ui.UiState
import com.ipvio.remote.ui.i18n.S
import com.ipvio.remote.ui.screens.*
import com.ipvio.remote.ui.theme.IpvioRemoteTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)

        setContent {
            val state by vm.state.collectAsState()
            val s = remember(state.appLang) { S(state.appLang) }
            val layoutDir = if (state.appLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(state.keepScreenOn) {
                if (state.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(state.toastMessage) {
                state.toastMessage?.let {
                    snackbarHostState.showSnackbar(it)
                    vm.clearToast()
                }
            }

            IpvioRemoteTheme(mode = state.themeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        if (state.showConnectSheet) {
                            ConnectScreen(
                                state = state,
                                s = s,
                                onScan = { vm.startAutoScan() },
                                onConnect = { h, p, c -> vm.connect(h, p, c) },
                                onRemoveSaved = { vm.removeSavedTv(it) },
                                onClose = { vm.openConnectSheet(false) }
                            )
                        } else {
                            MainAppScaffold(
                                state = state,
                                s = s,
                                vm = vm,
                                snackbarHostState = snackbarHostState
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val data = intent?.dataString ?: return
        vm.handleIncomingUrl(data)
    }
}

@Composable
private fun MainAppScaffold(
    state: UiState,
    s: S,
    vm: MainViewModel,
    snackbarHostState: SnackbarHostState
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .clickable { vm.openConnectSheet(true) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.isConnected) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.error
                                )
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(s.appTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                if (state.isConnected) "${s.connected} • ${state.connectedTv?.host}"
                                else s.notConnectedBanner,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.isConnected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { vm.openConnectSheet(true) }) {
                        Icon(
                            if (state.isConnected) Icons.Rounded.SwapHoriz else Icons.Rounded.WifiFind,
                            contentDescription = s.switchTv,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding()) {
                AnimatedVisibility(visible = state.isConnected && state.playerState.active) {
                    MiniNowPlayingBar(
                        state = state,
                        s = s,
                        onTogglePlay = { vm.control("pause") },
                        onStop = { vm.control("stop") }
                    )
                }
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    listOf(
                        Triple(MainTab.REMOTE, Icons.Rounded.SettingsRemote, s.navRemote),
                        Triple(MainTab.BROWSE, Icons.Rounded.Search, s.navBrowse),
                        Triple(MainTab.PLAYLISTS, Icons.Rounded.PlaylistPlay, s.navPlaylists),
                        Triple(MainTab.SPORTS, Icons.Rounded.SportsSoccer, s.navSports),
                        Triple(MainTab.SETTINGS, Icons.Rounded.Settings, s.navSettings)
                    ).forEach { (tab, icon, label) ->
                        NavigationBarItem(
                            selected = state.activeTab == tab,
                            onClick = { vm.setTab(tab) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (state.activeTab) {
                MainTab.REMOTE -> RemoteScreen(
                    state = state,
                    s = s,
                    onKey = { vm.sendKey(it) },
                    onControl = { c, v -> vm.control(c, v) },
                    onVoiceQuery = { q ->
                        vm.setTab(MainTab.BROWSE)
                        vm.performSearch(q)
                    },
                    onSetSleepTimer = { vm.setSleepTimer(it) },
                    onOpenConnect = { vm.openConnectSheet(true) }
                )
                MainTab.BROWSE -> BrowseScreen(
                    state = state,
                    s = s,
                    onQueryChange = { vm.updateSearchQuery(it) },
                    onSearch = { vm.performSearch(it) },
                    onSearchEpg = { q, up -> vm.searchEpg(q, up) },
                    onRefreshResume = { vm.refreshResume() },
                    onRefreshFavs = { vm.refreshFavorites() },
                    onToggleFav = { vm.toggleFavorite(it) },
                    onLoadCategories = { vm.loadBrowseCategories(it) },
                    onOpenGroup = { k, g -> vm.openBrowseGroup(k, g) },
                    onLoadMore = { vm.loadMoreBrowse(it) },
                    onOpenDetail = { id, k -> vm.openTitleDetail(id, k) },
                    onCloseDetail = { vm.closeTitleDetail() },
                    onPlay = { id, sn, ep -> vm.playOnTv(id, sn, ep) }
                )
                MainTab.PLAYLISTS -> PlaylistsScreen(
                    state = state,
                    s = s,
                    onRefresh = { vm.refreshPlaylists() },
                    onUseNow = { vm.usePlaylistNow(it) },
                    onPinPrimary = { vm.pinAsPrimary(it) },
                    onReturnToPrimary = { vm.returnToPrimary() },
                    onBrowseContent = { vm.setTab(MainTab.BROWSE) },
                    onRename = { i, n -> vm.renamePlaylist(i, n) },
                    onEditCreds = { i, srv, u, p -> vm.updateXtreamCreds(i, srv, u, p) },
                    onDelete = { vm.deletePlaylist(it) },
                    onAddM3u = { vm.addM3uPlaylist(it) },
                    onAddXtream = { h, u, p -> vm.addXtreamPlaylist(h, u, p) },
                    onAddStalker = { pt, m -> vm.addStalkerPlaylist(pt, m) }
                )
                MainTab.SPORTS -> SportsScreen(
                    state = state,
                    s = s,
                    onLoadView = { vm.loadSportGames(it) },
                    onPinGame = { vm.pinSportGame(it) },
                    onWatchGame = { vm.watchSportGame(it) },
                    onLoadLeagues = { vm.loadSportLeagues() },
                    onLoadTeams = { vm.loadSportTeams(it) },
                    onToggleTeamFav = { vm.toggleSportTeamFav(it) }
                )
                MainTab.SETTINGS -> SettingsScreen(
                    state = state,
                    s = s,
                    onSetTheme = { vm.setTheme(it) },
                    onSetAppLang = { vm.setLang(it) },
                    onSetHaptics = { vm.setHaptics(it) },
                    onSetKeepScreenOn = { vm.setKeepScreenOn(it) },
                    onOpenConnect = { vm.openConnectSheet(true) },
                    onDisconnect = { vm.disconnect() },
                    onLoadCategories = { vm.loadManagedCategories(it) },
                    onToggleCatHide = { g, h -> vm.toggleCategoryHidden(g, h) },
                    onToggleCatFav = { vm.toggleCategoryFav(it) },
                    onMoveCat = { g, d -> vm.moveCategory(g, d) },
                    onSetParental = { h, p -> vm.setParentalHide(h, p) },
                    onSetTvLang = { vm.setTvLanguage(it) }
                )
            }
        }
    }
}

@Composable
private fun MiniNowPlayingBar(
    state: UiState,
    s: S,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    state.playerState.title.ifBlank { s.nowPlaying },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusText = if (state.playerState.live) s.liveBadge
                else if (state.playerState.durSec > 0) "${fmtSec(state.playerState.posSec)} / ${fmtSec(state.playerState.durSec)}"
                else s.nowPlaying
                Text(statusText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onTogglePlay) {
                Icon(
                    if (state.playerState.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
            }
            IconButton(onClick = onStop) {
                Icon(Icons.Rounded.Stop, contentDescription = null)
            }
        }
    }
}

private fun fmtSec(sec: Long): String {
    val m = sec / 60
    val r = sec % 60
    return "%d:%02d".format(m, r)
}
