package com.ipvio.remote.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "ipvio_pulse_prefs")

class PrefsStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val LANG = stringPreferencesKey("app_lang")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val TOUCHPAD_MODE = booleanPreferencesKey("touchpad_mode")
        val LAST_TV_ID = stringPreferencesKey("last_tv_id")
        val SAVED_TVS = stringPreferencesKey("saved_tvs_json")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { ThemeMode.fromId(it[Keys.THEME]) }
    val appLang: Flow<AppLang> = context.dataStore.data.map { AppLang.fromCode(it[Keys.LANG]) }
    val hapticsEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.HAPTICS] ?: true }
    val keepScreenOn: Flow<Boolean> = context.dataStore.data.map { it[Keys.KEEP_SCREEN_ON] ?: true }
    val touchpadMode: Flow<Boolean> = context.dataStore.data.map { it[Keys.TOUCHPAD_MODE] ?: false }
    val lastTvId: Flow<String?> = context.dataStore.data.map { it[Keys.LAST_TV_ID] }
    val savedTvs: Flow<List<TvDevice>> = context.dataStore.data.map { decodeTvs(it[Keys.SAVED_TVS].orEmpty()) }

    suspend fun setTheme(mode: ThemeMode) { context.dataStore.edit { it[Keys.THEME] = mode.id } }
    suspend fun setLang(lang: AppLang) { context.dataStore.edit { it[Keys.LANG] = lang.code } }
    suspend fun setHaptics(enabled: Boolean) { context.dataStore.edit { it[Keys.HAPTICS] = enabled } }
    suspend fun setKeepScreenOn(enabled: Boolean) { context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled } }
    suspend fun setTouchpadMode(enabled: Boolean) { context.dataStore.edit { it[Keys.TOUCHPAD_MODE] = enabled } }

    suspend fun saveTv(device: TvDevice) {
        context.dataStore.edit { prefs ->
            val current = decodeTvs(prefs[Keys.SAVED_TVS].orEmpty()).toMutableList()
            val idx = current.indexOfFirst { it.id == device.id }
            if (idx >= 0) {
                val old = current[idx]
                current[idx] = device.copy(
                    primaryPlaylistIndex = if (device.primaryPlaylistIndex >= 0) device.primaryPlaylistIndex else old.primaryPlaylistIndex,
                    primaryPlaylistUrlHost = device.primaryPlaylistUrlHost.ifBlank { old.primaryPlaylistUrlHost }
                )
            } else {
                current.add(0, device)
            }
            prefs[Keys.SAVED_TVS] = encodeTvs(current)
            prefs[Keys.LAST_TV_ID] = device.id
        }
    }

    suspend fun setPrimaryPlaylist(tvId: String, playlistIndex: Int, playlistHost: String) {
        context.dataStore.edit { prefs ->
            val current = decodeTvs(prefs[Keys.SAVED_TVS].orEmpty()).toMutableList()
            val idx = current.indexOfFirst { it.id == tvId }
            if (idx >= 0) {
                current[idx] = current[idx].copy(
                    primaryPlaylistIndex = playlistIndex,
                    primaryPlaylistUrlHost = playlistHost
                )
                prefs[Keys.SAVED_TVS] = encodeTvs(current)
            }
        }
    }

    suspend fun removeTv(tvId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeTvs(prefs[Keys.SAVED_TVS].orEmpty()).filterNot { it.id == tvId }
            prefs[Keys.SAVED_TVS] = encodeTvs(current)
            if (prefs[Keys.LAST_TV_ID] == tvId) {
                prefs[Keys.LAST_TV_ID] = current.firstOrNull()?.id.orEmpty()
            }
        }
    }

    private fun encodeTvs(list: List<TvDevice>): String {
        val arr = JSONArray()
        for (tv in list) {
            arr.put(JSONObject().apply {
                put("host", tv.host)
                put("port", tv.port)
                put("name", tv.name)
                put("code", tv.code)
                put("pHost", tv.primaryPlaylistUrlHost)
                put("pIdx", tv.primaryPlaylistIndex)
            })
        }
        return arr.toString()
    }

    private fun decodeTvs(raw: String): List<TvDevice> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val host = o.optString("host")
                if (host.isBlank()) return@mapNotNull null
                TvDevice(
                    host = host,
                    port = o.optInt("port", 8765),
                    name = o.optString("name", "IPVIO TV"),
                    code = o.optString("code"),
                    primaryPlaylistUrlHost = o.optString("pHost"),
                    primaryPlaylistIndex = o.optInt("pIdx", -1)
                )
            }
        }.getOrDefault(emptyList())
    }
}
