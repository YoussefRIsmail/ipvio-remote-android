package com.ipvio.remote.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ipvio.remote.IpvioRemoteApp
import com.ipvio.remote.data.*
import com.ipvio.remote.network.IpvioClient
import com.ipvio.remote.network.IpvioScanner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MainTab { REMOTE, BROWSE, PLAYLISTS, SPORTS, SETTINGS }

data class UiState(
    val connectedTv: TvDevice? = null,
    val isConnected: Boolean = false,
    val showConnectSheet: Boolean = false,
    val activeTab: MainTab = MainTab.REMOTE,

    // Discovery
    val isScanning: Boolean = false,
    val scanProgress: Float = 0f,
    val discoveredTvs: List<DiscoveredTv> = emptyList(),
    val authErrorMsg: String? = null,
    val lockoutSec: Int = 0,
    val isConnecting: Boolean = false,

    // Preferences
    val themeMode: ThemeMode = ThemeMode.CINEMA_MIDNIGHT,
    val appLang: AppLang = AppLang.AR,
    val hapticsEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val savedTvs: List<TvDevice> = emptyList(),

    // Live player & sleep timer
    val playerState: PlayerState = PlayerState(),
    val sleepMinutesLeft: Int = 0,

    // Playlists
    val playlists: List<PlaylistItem> = emptyList(),
    val playlistsLoading: Boolean = false,
    val primaryPlaylistIndex: Int = -1,
    val primaryPlaylistHost: String = "",

    // Browse & search
    val searchQuery: String = "",
    val searchMovies: List<MediaItem> = emptyList(),
    val searchSeries: List<MediaItem> = emptyList(),
    val searchLive: List<MediaItem> = emptyList(),
    val progHits: List<ProgHit> = emptyList(),
    val resumeItems: List<ResumeItem> = emptyList(),
    val favItems: List<MediaItem> = emptyList(),
    val browseCategories: List<CategoryItem> = emptyList(),
    val browseItems: List<MediaItem> = emptyList(),
    val browseSelectedGroup: String? = null,
    val browseNextCursor: String? = null,
    val browseLoading: Boolean = false,
    val selectedInfo: TitleInfo? = null,
    val selectedEpisodes: List<EpisodeItem> = emptyList(),
    val detailLoading: Boolean = false,

    // Sports
    val sportGames: List<SportGame> = emptyList(),
    val sportOff: Boolean = false,
    val sportLoading: Boolean = false,
    val sportLeagues: List<SportLeague> = emptyList(),
    val sportTeams: List<SportTeam> = emptyList(),
    val selectedLeaguePath: String? = null,

    // TV Settings
    val managedCategories: List<CategoryItem> = emptyList(),
    val managedCatArea: String = "live",
    val parentalState: ParentalState = ParentalState(),
    val tvLangCurrent: String = "",
    val tvLanguages: List<TvLang> = emptyList(),

    // Feedback
    val toastMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = (application as IpvioRemoteApp).prefs
    val api = IpvioClient()

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var scanJob: Job? = null
    private var sleepJob: Job? = null
    private var lockoutJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                prefs.themeMode,
                prefs.appLang,
                prefs.hapticsEnabled,
                prefs.keepScreenOn,
                prefs.savedTvs
            ) { theme, lang, haptics, keepOn, saved ->
                Tuple5(theme, lang, haptics, keepOn, saved)
            }.collect { (theme, lang, haptics, keepOn, saved) ->
                val cur = _state.value.connectedTv
                val updatedCur = cur?.let { c -> saved.firstOrNull { it.id == c.id } ?: c }
                _state.update {
                    it.copy(
                        themeMode = theme,
                        appLang = lang,
                        hapticsEnabled = haptics,
                        keepScreenOn = keepOn,
                        savedTvs = saved,
                        connectedTv = updatedCur,
                        primaryPlaylistIndex = updatedCur?.primaryPlaylistIndex ?: it.primaryPlaylistIndex,
                        primaryPlaylistHost = updatedCur?.primaryPlaylistUrlHost ?: it.primaryPlaylistHost
                    )
                }
            }
        }

        // Auto-connect to the last saved TV silently on startup; if unreachable, start auto-scan
        viewModelScope.launch {
            val saved = prefs.savedTvs.first()
            val lastId = prefs.lastTvId.first()
            val candidate = saved.firstOrNull { it.id == lastId } ?: saved.firstOrNull()
            if (candidate != null && candidate.code.length == 4) {
                val ok = connectInternal(candidate.host, candidate.port, candidate.code, silent = true)
                if (!ok) {
                    startAutoScan()
                }
            } else {
                startAutoScan()
            }
        }
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    fun setTab(tab: MainTab) {
        _state.update { it.copy(activeTab = tab) }
        if (_state.value.isConnected) {
            when (tab) {
                MainTab.PLAYLISTS -> refreshPlaylists()
                MainTab.BROWSE -> {
                    if (_state.value.resumeItems.isEmpty()) refreshResume()
                    if (_state.value.favItems.isEmpty()) refreshFavorites()
                }
                MainTab.SPORTS -> loadSportGames("today")
                MainTab.SETTINGS -> {
                    refreshTvLanguages()
                    refreshParental()
                }
                else -> {}
            }
        }
    }

    fun openConnectSheet(show: Boolean) {
        _state.update { it.copy(showConnectSheet = show, authErrorMsg = null) }
        if (show && _state.value.discoveredTvs.isEmpty() && !_state.value.isScanning) {
            startAutoScan()
        }
    }

    fun clearToast() {
        _state.update { it.copy(toastMessage = null) }
    }

    private fun showToast(msg: String) {
        _state.update { it.copy(toastMessage = msg) }
    }

    // ─── Preferences ────────────────────────────────────────────────────────

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { prefs.setTheme(mode) }
    fun setLang(lang: AppLang) = viewModelScope.launch { prefs.setLang(lang) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { prefs.setHaptics(enabled) }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch { prefs.setKeepScreenOn(enabled) }

    // ─── Discovery & Connection ─────────────────────────────────────────────

    fun startAutoScan() {
        if (scanJob?.isActive == true) return
        _state.update { it.copy(isScanning = true, scanProgress = 0f, discoveredTvs = emptyList()) }
        scanJob = viewModelScope.launch {
            IpvioScanner.scanLan(
                onProgress = { p -> _state.update { it.copy(scanProgress = p) } },
                onFound = { tv ->
                    _state.update { st ->
                        if (st.discoveredTvs.any { it.id == tv.id }) st
                        else st.copy(discoveredTvs = (st.discoveredTvs + tv).sortedBy { it.latencyMs })
                    }
                }
            )
            _state.update { it.copy(isScanning = false, scanProgress = 1f) }
        }
    }

    fun handleIncomingUrl(rawUrl: String) {
        val parsed = IpvioScanner.parseUrl(rawUrl) ?: return
        if (parsed.code.length == 4) {
            connect(parsed.host, parsed.port, parsed.code)
        } else {
            _state.update { it.copy(showConnectSheet = true) }
        }
    }

    fun connect(host: String, port: Int, code: String, name: String = "IPVIO TV") {
        if (_state.value.lockoutSec > 0) return
        viewModelScope.launch {
            connectInternal(host.trim(), port, code.trim(), name = name, silent = false)
        }
    }

    private suspend fun connectInternal(
        host: String,
        port: Int,
        code: String,
        name: String = "IPVIO TV",
        silent: Boolean
    ): Boolean {
        _state.update { it.copy(isConnecting = true, authErrorMsg = null) }
        api.configure(host, port, code)
        return when (val r = api.getState()) {
            is ApiResult.Ok -> {
                val existing = _state.value.savedTvs.firstOrNull { it.id == "$host:$port" }
                val device = TvDevice(
                    host = host,
                    port = port,
                    name = existing?.name ?: name,
                    code = code,
                    primaryPlaylistUrlHost = existing?.primaryPlaylistUrlHost.orEmpty(),
                    primaryPlaylistIndex = existing?.primaryPlaylistIndex ?: -1
                )
                prefs.saveTv(device)
                _state.update {
                    it.copy(
                        isConnecting = false,
                        isConnected = true,
                        connectedTv = device,
                        primaryPlaylistIndex = device.primaryPlaylistIndex,
                        primaryPlaylistHost = device.primaryPlaylistUrlHost,
                        showConnectSheet = false,
                        playerState = r.data,
                        authErrorMsg = null
                    )
                }
                startPolling()
                refreshPlaylists()
                refreshResume()
                refreshFavorites()
                true
            }
            is ApiResult.AuthError -> {
                if (r.locked) startLockoutTimer()
                _state.update {
                    it.copy(
                        isConnecting = false,
                        isConnected = false,
                        authErrorMsg = if (r.locked) "locked" else "wrong"
                    )
                }
                if (!silent) showToast(if (r.locked) "Locked (429)" else "Wrong PIN (403)")
                false
            }
            is ApiResult.Error -> {
                _state.update {
                    it.copy(
                        isConnecting = false,
                        isConnected = false,
                        authErrorMsg = if (silent) null else r.message
                    )
                }
                false
            }
        }
    }

    private fun startLockoutTimer() {
        lockoutJob?.cancel()
        lockoutJob = viewModelScope.launch {
            for (sec in 60 downTo 1) {
                _state.update { it.copy(lockoutSec = sec) }
                delay(1000)
            }
            _state.update { it.copy(lockoutSec = 0, authErrorMsg = null) }
        }
    }

    fun disconnect() {
        pollJob?.cancel()
        _state.update {
            it.copy(
                isConnected = false,
                playerState = PlayerState(),
                playlists = emptyList(),
                showConnectSheet = false
            )
        }
    }

    fun removeSavedTv(tvId: String) {
        viewModelScope.launch {
            prefs.removeTv(tvId)
            if (_state.value.connectedTv?.id == tvId) {
                disconnect()
            }
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive && _state.value.isConnected) {
                when (val r = api.getState()) {
                    is ApiResult.Ok -> _state.update { it.copy(playerState = r.data) }
                    is ApiResult.AuthError -> {
                        _state.update { it.copy(isConnected = false, showConnectSheet = true, authErrorMsg = "wrong") }
                        break
                    }
                    is ApiResult.Error -> {
                        // Keep trying gently without immediately kicking user out on single packet drop
                    }
                }
                delay(2000)
            }
        }
    }

    // ─── Remote & Sleep Timer ───────────────────────────────────────────────

    fun sendKey(key: String, repeat: Int = 0, hold: Boolean = false) {
        if (!_state.value.isConnected) {
            _state.update { it.copy(showConnectSheet = true) }
            return
        }
        viewModelScope.launch { api.sendKey(key, repeat, hold) }
    }

    fun control(cmd: String, value: String = "") {
        if (!_state.value.isConnected) {
            _state.update { it.copy(showConnectSheet = true) }
            return
        }
        viewModelScope.launch {
            api.control(cmd, value)
            delay(180)
            (api.getState() as? ApiResult.Ok)?.let { r ->
                _state.update { it.copy(playerState = r.data) }
            }
        }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepMinutesLeft = 0) }
            return
        }
        _state.update { it.copy(sleepMinutesLeft = minutes) }
        sleepJob = viewModelScope.launch {
            for (m in minutes downTo 1) {
                _state.update { it.copy(sleepMinutesLeft = m) }
                delay(60_000L)
            }
            _state.update { it.copy(sleepMinutesLeft = 0) }
            api.control("stop")
        }
    }

    // ─── Playlists ──────────────────────────────────────────────────────────

    fun refreshPlaylists() {
        if (!_state.value.isConnected) return
        viewModelScope.launch {
            _state.update { it.copy(playlistsLoading = true) }
            when (val r = api.getPlaylists()) {
                is ApiResult.Ok -> {
                    val tv = _state.value.connectedTv
                    // If no pinned primary saved yet, default to the currently active TV list locally
                    val curActive = r.data.firstOrNull { it.activeOnTv }
                    if (tv != null && tv.primaryPlaylistIndex < 0 && curActive != null) {
                        prefs.setPrimaryPlaylist(tv.id, curActive.index, curActive.host)
                    }
                    _state.update { it.copy(playlists = r.data, playlistsLoading = false) }
                }
                else -> _state.update { it.copy(playlistsLoading = false) }
            }
        }
    }

    fun usePlaylistNow(index: Int) {
        viewModelScope.launch {
            when (api.setMainPlaylist(index)) {
                is ApiResult.Ok -> {
                    delay(450)
                    refreshPlaylists()
                    // Clear stale browse caches so the new playlist's content loads immediately
                    _state.update {
                        it.copy(
                            browseCategories = emptyList(),
                            browseItems = emptyList(),
                            browseSelectedGroup = null,
                            resumeItems = emptyList(),
                            favItems = emptyList()
                        )
                    }
                    showToast("Switched active playlist")
                }
                else -> showToast("Failed to switch playlist")
            }
        }
    }

    fun pinAsPrimary(item: PlaylistItem) {
        val tv = _state.value.connectedTv ?: return
        viewModelScope.launch {
            prefs.setPrimaryPlaylist(tv.id, item.index, item.host)
            _state.update { it.copy(primaryPlaylistIndex = item.index, primaryPlaylistHost = item.host) }
            showToast("Pinned as primary")
        }
    }

    fun returnToPrimary() {
        val st = _state.value
        val target = st.playlists.firstOrNull {
            it.index == st.primaryPlaylistIndex || (st.primaryPlaylistHost.isNotBlank() && it.host == st.primaryPlaylistHost)
        } ?: return
        usePlaylistNow(target.index)
    }

    fun renamePlaylist(index: Int, newName: String) {
        viewModelScope.launch {
            if (api.renamePlaylist(index, newName) is ApiResult.Ok) {
                delay(250)
                refreshPlaylists()
            }
        }
    }

    fun updateXtreamCreds(index: Int, server: String, user: String, pass: String) {
        viewModelScope.launch {
            if (api.updateXtreamCreds(index, server, user, pass) is ApiResult.Ok) {
                delay(400)
                refreshPlaylists()
            }
        }
    }

    fun deletePlaylist(index: Int) {
        viewModelScope.launch {
            if (api.deletePlaylist(index) is ApiResult.Ok) {
                delay(400)
                refreshPlaylists()
            }
        }
    }

    fun addM3uPlaylist(url: String) {
        viewModelScope.launch {
            if (api.addM3uPlaylist(url) is ApiResult.Ok) {
                showToast("Sent M3U to TV")
                delay(1200)
                refreshPlaylists()
            }
        }
    }

    fun addXtreamPlaylist(host: String, user: String, pass: String) {
        viewModelScope.launch {
            if (api.addXtreamPlaylist(host, user, pass) is ApiResult.Ok) {
                showToast("Sent Xtream login to TV")
                delay(1200)
                refreshPlaylists()
            }
        }
    }

    fun addStalkerPlaylist(portal: String, mac: String) {
        viewModelScope.launch {
            if (api.addStalkerPlaylist(portal, mac) is ApiResult.Ok) {
                showToast("Sent Stalker portal to TV")
                delay(1200)
                refreshPlaylists()
            }
        }
    }

    // ─── Search & Browse ────────────────────────────────────────────────────

    fun updateSearchQuery(q: String) {
        _state.update { it.copy(searchQuery = q) }
    }

    fun performSearch(query: String = _state.value.searchQuery) {
        if (!_state.value.isConnected || query.isBlank()) return
        _state.update { it.copy(searchQuery = query, browseLoading = true) }
        viewModelScope.launch {
            when (val r = api.search(query)) {
                is ApiResult.Ok -> _state.update {
                    it.copy(
                        searchMovies = r.data.movies,
                        searchSeries = r.data.series,
                        searchLive = r.data.live,
                        browseLoading = false
                    )
                }
                else -> _state.update { it.copy(browseLoading = false) }
            }
        }
    }

    fun searchEpg(query: String = _state.value.searchQuery, upcoming: Boolean = false) {
        if (!_state.value.isConnected || query.isBlank()) return
        _state.update { it.copy(browseLoading = true) }
        viewModelScope.launch {
            when (val r = api.searchPrograms(query, upcoming)) {
                is ApiResult.Ok -> _state.update { it.copy(progHits = r.data, browseLoading = false) }
                else -> _state.update { it.copy(browseLoading = false) }
            }
        }
    }

    fun refreshResume() {
        if (!_state.value.isConnected) return
        viewModelScope.launch {
            (api.getResume() as? ApiResult.Ok)?.let { r ->
                _state.update { it.copy(resumeItems = r.data) }
            }
        }
    }

    fun refreshFavorites() {
        if (!_state.value.isConnected) return
        viewModelScope.launch {
            (api.getFavorites() as? ApiResult.Ok)?.let { r ->
                _state.update { it.copy(favItems = r.data) }
            }
        }
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch {
            if (api.toggleFavorite(id) is ApiResult.Ok) {
                delay(200)
                refreshFavorites()
            }
        }
    }

    fun loadBrowseCategories(kind: String) {
        if (!_state.value.isConnected) return
        _state.update { it.copy(browseLoading = true, browseSelectedGroup = null, browseItems = emptyList(), browseNextCursor = null) }
        viewModelScope.launch {
            val res = if (kind == "l") api.getLiveCategories() else api.browseCategories(kind)
            when (res) {
                is ApiResult.Ok -> _state.update { it.copy(browseCategories = res.data, browseLoading = false) }
                else -> _state.update { it.copy(browseLoading = false) }
            }
        }
    }

    fun openBrowseGroup(kind: String, group: String) {
        _state.update { it.copy(browseLoading = true, browseSelectedGroup = group, browseItems = emptyList(), browseNextCursor = null) }
        viewModelScope.launch {
            if (kind == "l") {
                when (val r = api.getChannels(group)) {
                    is ApiResult.Ok -> _state.update { it.copy(browseItems = r.data, browseLoading = false) }
                    else -> _state.update { it.copy(browseLoading = false) }
                }
            } else {
                when (val r = api.browsePage(kind, group)) {
                    is ApiResult.Ok -> _state.update {
                        it.copy(browseItems = r.data.first, browseNextCursor = r.data.second, browseLoading = false)
                    }
                    else -> _state.update { it.copy(browseLoading = false) }
                }
            }
        }
    }

    fun loadMoreBrowse(kind: String) {
        val group = _state.value.browseSelectedGroup ?: return
        val cursor = _state.value.browseNextCursor ?: return
        viewModelScope.launch {
            (api.browsePage(kind, group, cursor) as? ApiResult.Ok)?.let { r ->
                _state.update {
                    it.copy(browseItems = it.browseItems + r.data.first, browseNextCursor = r.data.second)
                }
            }
        }
    }

    fun openTitleDetail(id: String, kind: String) {
        if (kind == "l") {
            playOnTv(id)
            return
        }
        _state.update { it.copy(detailLoading = true, selectedInfo = null, selectedEpisodes = emptyList()) }
        viewModelScope.launch {
            val info = (api.getInfo(id) as? ApiResult.Ok)?.data
            val eps = if (kind == "s") (api.getEpisodes(id) as? ApiResult.Ok)?.data.orEmpty() else emptyList()
            _state.update { it.copy(selectedInfo = info, selectedEpisodes = eps, detailLoading = false) }
        }
    }

    fun closeTitleDetail() {
        _state.update { it.copy(selectedInfo = null, selectedEpisodes = emptyList(), detailLoading = false) }
    }

    fun playOnTv(id: String, season: Int = 0, ep: Int = 0) {
        if (!_state.value.isConnected) {
            _state.update { it.copy(showConnectSheet = true) }
            return
        }
        viewModelScope.launch {
            api.play(id, season, ep)
            delay(350)
            (api.getState() as? ApiResult.Ok)?.let { r ->
                _state.update { it.copy(playerState = r.data) }
            }
        }
    }

    // ─── Sports Hub ─────────────────────────────────────────────────────────

    fun loadSportGames(view: String) {
        if (!_state.value.isConnected) return
        _state.update { it.copy(sportLoading = true) }
        viewModelScope.launch {
            when (val r = api.getSportGames(view)) {
                is ApiResult.Ok -> _state.update {
                    it.copy(sportOff = r.data.first, sportGames = r.data.second, sportLoading = false)
                }
                else -> _state.update { it.copy(sportLoading = false) }
            }
        }
    }

    fun pinSportGame(key: String) {
        viewModelScope.launch {
            (api.pinSportGame(key) as? ApiResult.Ok)?.let { r ->
                _state.update { st ->
                    st.copy(sportGames = st.sportGames.map { if (it.key == key) it.copy(pinned = r.data) else it })
                }
            }
        }
    }

    fun watchSportGame(key: String) {
        viewModelScope.launch {
            when (val r = api.watchSportGame(key)) {
                is ApiResult.Ok -> {
                    if (r.data != null) showToast("▶ ${r.data}")
                    else showToast("No matching channel found")
                }
                else -> {}
            }
        }
    }

    fun loadSportLeagues() {
        if (!_state.value.isConnected) return
        viewModelScope.launch {
            (api.getSportLeagues() as? ApiResult.Ok)?.let { r ->
                _state.update { it.copy(sportLeagues = r.data) }
            }
        }
    }

    fun loadSportTeams(leaguePath: String) {
        _state.update { it.copy(selectedLeaguePath = leaguePath, sportTeams = emptyList()) }
        viewModelScope.launch {
            (api.getSportTeams(leaguePath) as? ApiResult.Ok)?.let { r ->
                _state.update { it.copy(sportTeams = r.data) }
            }
        }
    }

    fun toggleSportTeamFav(teamId: String) {
        val lp = _state.value.selectedLeaguePath ?: return
        viewModelScope.launch {
            (api.toggleSportTeamFav(lp, teamId) as? ApiResult.Ok)?.let { r ->
                _state.update { st ->
                    st.copy(sportTeams = st.sportTeams.map { if (it.id == teamId) it.copy(fav = r.data) else it })
                }
            }
        }
    }

    // ─── Categories, Parental & TV Language ─────────────────────────────────

    fun loadManagedCategories(area: String) {
        if (!_state.value.isConnected) return
        _state.update { it.copy(managedCatArea = area) }
        viewModelScope.launch {
            (api.getManagedCategories(area) as? ApiResult.Ok)?.let { r ->
                _state.update { it.copy(managedCategories = r.data) }
            }
        }
    }

    fun toggleCategoryHidden(group: String, hide: Boolean) {
        val area = _state.value.managedCatArea
        viewModelScope.launch {
            api.setCategoryHidden(area, group, hide)
            delay(180)
            loadManagedCategories(area)
        }
    }

    fun toggleCategoryFav(group: String) {
        viewModelScope.launch {
            api.toggleCategoryFav(group)
            delay(180)
            loadManagedCategories(_state.value.managedCatArea)
        }
    }

    fun moveCategory(group: String, dir: String) {
        val area = _state.value.managedCatArea
        viewModelScope.launch {
            api.moveCategory(area, group, dir)
            delay(180)
            loadManagedCategories(area)
        }
    }

    fun refreshParental() {
        if (!_state.value.isConnected) return
        viewModelScope.launch {
            (api.getParental() as? ApiResult.Ok)?.let { r ->
                _state.update { it.copy(parentalState = r.data) }
            }
        }
    }

    fun setParentalHide(hide: Boolean, pin: String = "") {
        viewModelScope.launch {
            (api.setParental(hide, pin) as? ApiResult.Ok)?.let { r ->
                if (r.data) refreshParental() else showToast("Wrong parental PIN")
            }
        }
    }

    fun refreshTvLanguages() {
        if (!_state.value.isConnected) return
        viewModelScope.launch {
            (api.getTvLanguages() as? ApiResult.Ok)?.let { r ->
                _state.update { it.copy(tvLangCurrent = r.data.first, tvLanguages = r.data.second) }
            }
        }
    }

    fun setTvLanguage(code: String) {
        viewModelScope.launch {
            if (api.setTvLanguage(code) is ApiResult.Ok) {
                _state.update { it.copy(tvLangCurrent = code) }
            }
        }
    }
}
