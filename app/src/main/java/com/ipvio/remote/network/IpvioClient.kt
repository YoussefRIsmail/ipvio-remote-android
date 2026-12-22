package com.ipvio.remote.network

import com.ipvio.remote.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class IpvioClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Volatile var baseUrl: String = ""
    @Volatile var code: String = ""

    fun configure(host: String, port: Int, pin: String) {
        baseUrl = "http://$host:$port"
        code = pin.trim()
    }

    private suspend fun getJson(path: String, params: Map<String, String> = emptyMap()): ApiResult<String> =
        withContext(Dispatchers.IO) {
            if (baseUrl.isBlank()) return@withContext ApiResult.Error("Not connected")
            val urlBuilder = "$baseUrl/api/$path".toHttpUrlOrNull()?.newBuilder()
                ?: return@withContext ApiResult.Error("Invalid URL")
            urlBuilder.addQueryParameter("code", code)
            for ((k, v) in params) urlBuilder.addQueryParameter(k, v)
            runCatching {
                val req = Request.Builder().url(urlBuilder.build()).get().build()
                client.newCall(req).execute().use { resp ->
                    when (resp.code) {
                        403 -> ApiResult.AuthError(locked = false)
                        429 -> ApiResult.AuthError(locked = true)
                        in 200..299 -> ApiResult.Ok(resp.body?.string().orEmpty())
                        else -> ApiResult.Error("HTTP ${resp.code}", resp.code)
                    }
                }
            }.getOrElse { e ->
                ApiResult.Error(e.message ?: "Network error")
            }
        }

    suspend fun getState(): ApiResult<PlayerState> = when (val r = getJson("state")) {
        is ApiResult.Ok -> runCatching {
            val o = JSONObject(r.data)
            ApiResult.Ok(
                PlayerState(
                    active = o.optBoolean("a", o.optBoolean("active", false)),
                    title = o.optString("t", o.optString("title", "")),
                    playing = o.optBoolean("p", o.optBoolean("playing", false)),
                    posSec = o.optLong("pos", 0),
                    durSec = o.optLong("dur", 0),
                    live = o.optBoolean("l", o.optBoolean("live", false))
                )
            )
        }.getOrElse { ApiResult.Error("Parse error") }
        is ApiResult.AuthError -> r
        is ApiResult.Error -> r
    }

    suspend fun sendKey(key: String, repeat: Int = 0, hold: Boolean = false): ApiResult<Boolean> {
        val params = mutableMapOf("k" to key)
        if (repeat > 0) params["r"] = repeat.toString()
        if (hold) params["hold"] = "1"
        return when (val r = getJson("key", params)) {
            is ApiResult.Ok -> ApiResult.Ok(r.data.contains("true"))
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun control(cmd: String, value: String = ""): ApiResult<Boolean> {
        val params = mutableMapOf("c" to cmd)
        if (value.isNotEmpty()) params["v"] = value
        return when (val r = getJson("ctl", params)) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun play(id: String, season: Int = 0, ep: Int = 0): ApiResult<Boolean> {
        val params = mutableMapOf("id" to id)
        if (season > 0) params["s"] = season.toString()
        if (ep > 0) params["e"] = ep.toString()
        return when (val r = getJson("play", params)) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }
    }

    // ─── Playlists ──────────────────────────────────────────────────────────

    suspend fun getPlaylists(): ApiResult<List<PlaylistItem>> = when (val r = getJson("pls")) {
        is ApiResult.Ok -> runCatching {
            val arr = JSONArray(r.data)
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PlaylistItem(
                    index = o.optInt("i", i),
                    name = o.optString("n", "Playlist ${i + 1}"),
                    host = o.optString("h", ""),
                    activeOnTv = o.optBoolean("a", false),
                    isXtream = o.optBoolean("x", false),
                    server = o.optString("s", ""),
                    user = o.optString("u", "")
                )
            }
            ApiResult.Ok(list)
        }.getOrElse { ApiResult.Error("Parse error") }
        is ApiResult.AuthError -> r
        is ApiResult.Error -> r
    }

    suspend fun setMainPlaylist(index: Int): ApiResult<Boolean> =
        when (val r = getJson("plmain", mapOf("i" to index.toString()))) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun renamePlaylist(index: Int, name: String): ApiResult<Boolean> =
        when (val r = getJson("plren", mapOf("i" to index.toString(), "n" to name))) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun updateXtreamCreds(index: Int, server: String, user: String, pass: String): ApiResult<Boolean> =
        when (val r = getJson("plcred", mapOf("i" to index.toString(), "s" to server, "u" to user, "p" to pass))) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun deletePlaylist(index: Int): ApiResult<Boolean> =
        when (val r = getJson("pldel", mapOf("i" to index.toString()))) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun addM3uPlaylist(url: String): ApiResult<Boolean> = postSend(mapOf("url" to url))

    suspend fun addXtreamPlaylist(host: String, user: String, pass: String): ApiResult<Boolean> =
        postSend(mapOf("host" to host, "user" to user, "pass" to pass))

    suspend fun addStalkerPlaylist(portal: String, mac: String): ApiResult<Boolean> =
        postSend(mapOf("portal" to portal, "mac" to mac))

    private suspend fun postSend(fields: Map<String, String>): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank()) return@withContext ApiResult.Error("Not connected")
        val form = FormBody.Builder().add("code", code)
        for ((k, v) in fields) form.add(k, v)
        runCatching {
            val req = Request.Builder().url("$baseUrl/send").post(form.build()).build()
            client.newCall(req).execute().use { resp ->
                when (resp.code) {
                    403 -> ApiResult.AuthError(false)
                    429 -> ApiResult.AuthError(true)
                    in 200..299 -> ApiResult.Ok(true)
                    else -> ApiResult.Error("HTTP ${resp.code}", resp.code)
                }
            }
        }.getOrElse { ApiResult.Error(it.message ?: "Network error") }
    }

    // ─── Search, Browse & Content ───────────────────────────────────────────

    data class SearchResult(val movies: List<MediaItem>, val series: List<MediaItem>, val live: List<MediaItem>, val loading: Boolean = false)

    suspend fun search(query: String): ApiResult<SearchResult> =
        when (val r = getJson("search", mapOf("q" to query))) {
            is ApiResult.Ok -> runCatching {
                val o = JSONObject(r.data)
                if (o.optBoolean("loading", false)) {
                    ApiResult.Ok(SearchResult(emptyList(), emptyList(), emptyList(), loading = true))
                } else {
                    ApiResult.Ok(
                        SearchResult(
                            movies = parseItems(o.optJSONArray("m"), "m"),
                            series = parseItems(o.optJSONArray("s"), "s"),
                            live = parseItems(o.optJSONArray("l"), "l")
                        )
                    )
                }
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun searchPrograms(query: String, upcoming: Boolean = false): ApiResult<List<ProgHit>> =
        when (val r = getJson("prog", mapOf("q" to query, "t" to if (upcoming) "up" else "live"))) {
            is ApiResult.Ok -> runCatching {
                val arr = JSONArray(r.data)
                ApiResult.Ok((0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ProgHit(
                        channelId = o.optString("id"),
                        channelName = o.optString("ch"),
                        title = o.optString("t"),
                        start = o.optLong("s"),
                        end = o.optLong("e")
                    )
                })
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun getResume(): ApiResult<List<ResumeItem>> = when (val r = getJson("resume")) {
        is ApiResult.Ok -> runCatching {
            val arr = JSONArray(r.data)
            ApiResult.Ok((0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ResumeItem(
                    id = o.optString("id"),
                    title = o.optString("t"),
                    kind = o.optString("k", "m"),
                    season = o.optInt("s", 0),
                    episode = o.optInt("e", 0),
                    pct = o.optInt("p", 0),
                    poster = o.optString("img", "")
                )
            })
        }.getOrElse { ApiResult.Error("Parse error") }
        is ApiResult.AuthError -> r
        is ApiResult.Error -> r
    }

    suspend fun getFavorites(): ApiResult<List<MediaItem>> = when (val r = getJson("favs")) {
        is ApiResult.Ok -> runCatching {
            ApiResult.Ok(parseItems(JSONArray(r.data), "l"))
        }.getOrElse { ApiResult.Error("Parse error") }
        is ApiResult.AuthError -> r
        is ApiResult.Error -> r
    }

    suspend fun toggleFavorite(id: String): ApiResult<Boolean> =
        when (val r = getJson("fav", mapOf("id" to id))) {
            is ApiResult.Ok -> ApiResult.Ok(JSONObject(r.data).optBoolean("f", false))
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun getLiveCategories(): ApiResult<List<CategoryItem>> = when (val r = getJson("cats")) {
        is ApiResult.Ok -> runCatching {
            val arr = JSONArray(r.data)
            ApiResult.Ok((0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                CategoryItem(group = o.optString("g"), count = o.optInt("n", 0))
            })
        }.getOrElse { ApiResult.Error("Parse error") }
        is ApiResult.AuthError -> r
        is ApiResult.Error -> r
    }

    suspend fun getChannels(group: String): ApiResult<List<MediaItem>> =
        when (val r = getJson("channels", mapOf("g" to group))) {
            is ApiResult.Ok -> runCatching {
                ApiResult.Ok(parseItems(JSONArray(r.data), "l"))
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun browseCategories(kind: String): ApiResult<List<CategoryItem>> =
        when (val r = getJson("browse", mapOf("k" to kind))) {
            is ApiResult.Ok -> runCatching {
                val arr = JSONArray(r.data)
                ApiResult.Ok((0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CategoryItem(group = o.optString("g"), count = o.optInt("n", 0))
                })
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun browsePage(kind: String, group: String, cursor: String = ""): ApiResult<Pair<List<MediaItem>, String?>> {
        val params = mutableMapOf("k" to kind, "g" to group)
        if (cursor.isNotEmpty()) params["o"] = cursor
        return when (val r = getJson("browse", params)) {
            is ApiResult.Ok -> runCatching {
                val o = JSONObject(r.data)
                val items = parseItems(o.optJSONArray("i"), kind)
                val next = o.optString("n").takeIf { it.isNotBlank() && it != "null" }
                ApiResult.Ok(items to next)
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun getInfo(id: String): ApiResult<TitleInfo> =
        when (val r = getJson("info", mapOf("id" to id))) {
            is ApiResult.Ok -> runCatching {
                val o = JSONObject(r.data)
                val gnArr = o.optJSONArray("gn")
                val genres = if (gnArr != null) (0 until gnArr.length()).map { gnArr.optString(it) } else emptyList()
                ApiResult.Ok(
                    TitleInfo(
                        id = o.optString("id"),
                        title = o.optString("t"),
                        kind = o.optString("k", "m"),
                        year = o.optInt("y", 0),
                        poster = o.optString("p"),
                        backdrop = o.optString("b"),
                        overview = o.optString("o"),
                        rating = o.optDouble("r", 0.0),
                        genres = genres,
                        runtime = o.optInt("rt", 0),
                        pct = o.optInt("pc", 0),
                        season = o.optInt("s", 0),
                        ep = o.optInt("e", 0)
                    )
                )
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun getEpisodes(id: String): ApiResult<List<EpisodeItem>> =
        when (val r = getJson("eps", mapOf("id" to id))) {
            is ApiResult.Ok -> runCatching {
                val arr = JSONArray(r.data)
                ApiResult.Ok((0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    EpisodeItem(
                        season = o.optInt("s", 1),
                        num = o.optInt("e", o.optInt("n", i + 1)),
                        title = o.optString("t", "Episode ${i + 1}")
                    )
                })
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    // ─── Categories Management ──────────────────────────────────────────────

    suspend fun getManagedCategories(area: String): ApiResult<List<CategoryItem>> =
        when (val r = getJson("vcats", mapOf("a" to area))) {
            is ApiResult.Ok -> runCatching {
                val o = JSONObject(r.data)
                val arr = o.optJSONArray("c") ?: JSONArray()
                ApiResult.Ok((0 until arr.length()).map { i ->
                    val item = arr.getJSONObject(i)
                    CategoryItem(
                        group = item.optString("g"),
                        count = item.optInt("n", 0),
                        label = item.optString("l"),
                        hidden = item.optBoolean("h", false),
                        fav = item.optBoolean("f", false),
                        isGenre = item.optBoolean("gen", false)
                    )
                })
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun setCategoryHidden(area: String, group: String, hide: Boolean): ApiResult<Boolean> =
        when (val r = getJson("vhide", mapOf("a" to area, "g" to group, "h" to if (hide) "1" else "0"))) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun toggleCategoryFav(group: String): ApiResult<Boolean> =
        when (val r = getJson("vfav", mapOf("g" to group))) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun moveCategory(area: String, group: String, dir: String): ApiResult<Boolean> =
        when (val r = getJson("vmove", mapOf("a" to area, "g" to group, "d" to dir))) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    // ─── Parental & TV Language ─────────────────────────────────────────────

    suspend fun getParental(): ApiResult<ParentalState> = when (val r = getJson("adult")) {
        is ApiResult.Ok -> runCatching {
            val o = JSONObject(r.data)
            ApiResult.Ok(ParentalState(pinSet = o.optBoolean("pin", false), hideAdult = o.optBoolean("hide", true)))
        }.getOrElse { ApiResult.Error("Parse error") }
        is ApiResult.AuthError -> r
        is ApiResult.Error -> r
    }

    suspend fun setParental(hide: Boolean, pin: String = ""): ApiResult<Boolean> {
        val params = mutableMapOf("v" to if (hide) "1" else "0")
        if (pin.isNotEmpty()) params["pin"] = pin
        return when (val r = getJson("adultset", params)) {
            is ApiResult.Ok -> ApiResult.Ok(JSONObject(r.data).optBoolean("ok", true))
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun getTvLanguages(): ApiResult<Pair<String, List<TvLang>>> = when (val r = getJson("langs")) {
        is ApiResult.Ok -> runCatching {
            val o = JSONObject(r.data)
            val current = o.optString("c", "")
            val arr = o.optJSONArray("l") ?: JSONArray()
            val list = (0 until arr.length()).map { i ->
                val it = arr.getJSONObject(i)
                TvLang(it.optString("c"), it.optString("n"))
            }
            ApiResult.Ok(current to list)
        }.getOrElse { ApiResult.Error("Parse error") }
        is ApiResult.AuthError -> r
        is ApiResult.Error -> r
    }

    suspend fun setTvLanguage(code: String): ApiResult<Boolean> =
        when (val r = getJson("setlang", mapOf("c" to code))) {
            is ApiResult.Ok -> ApiResult.Ok(true)
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    // ─── Sports Hub ─────────────────────────────────────────────────────────

    suspend fun getSportGames(view: String): ApiResult<Pair<Boolean, List<SportGame>>> =
        when (val r = getJson("sport", mapOf("v" to view))) {
            is ApiResult.Ok -> runCatching {
                val trimmed = r.data.trim()
                if (trimmed.startsWith("{")) {
                    val o = JSONObject(trimmed)
                    if (o.optBoolean("off", false)) return@runCatching ApiResult.Ok(true to emptyList())
                }
                val arr = JSONArray(trimmed)
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    SportGame(
                        key = o.optString("k"),
                        league = o.optString("lg"),
                        title = o.optString("ti"),
                        home = o.optString("h"),
                        away = o.optString("a"),
                        homeScore = o.optString("hs"),
                        awayScore = o.optString("as"),
                        state = o.optInt("st", 0),
                        detail = o.optString("d"),
                        startSec = o.optLong("t", 0),
                        watchable = o.optBoolean("w", false),
                        fav = o.optBoolean("f", false),
                        pinned = o.optBoolean("p", false)
                    )
                }
                ApiResult.Ok(false to list)
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun pinSportGame(key: String): ApiResult<Boolean> =
        when (val r = getJson("spin", mapOf("k" to key))) {
            is ApiResult.Ok -> ApiResult.Ok(JSONObject(r.data).optBoolean("p", false))
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun watchSportGame(key: String): ApiResult<String?> =
        when (val r = getJson("swatch", mapOf("k" to key))) {
            is ApiResult.Ok -> {
                val o = JSONObject(r.data)
                if (o.optBoolean("ok", false)) ApiResult.Ok(o.optString("ch")) else ApiResult.Ok(null)
            }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun getSportLeagues(): ApiResult<List<SportLeague>> = when (val r = getJson("sleagues")) {
        is ApiResult.Ok -> runCatching {
            val arr = JSONArray(r.data)
            ApiResult.Ok((0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SportLeague(o.optString("p"), o.optString("n"))
            })
        }.getOrElse { ApiResult.Error("Parse error") }
        is ApiResult.AuthError -> r
        is ApiResult.Error -> r
    }

    suspend fun getSportTeams(leaguePath: String): ApiResult<List<SportTeam>> =
        when (val r = getJson("steams", mapOf("p" to leaguePath))) {
            is ApiResult.Ok -> runCatching {
                val arr = JSONArray(r.data)
                ApiResult.Ok((0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    SportTeam(o.optString("id"), o.optString("n"), o.optBoolean("f", false))
                })
            }.getOrElse { ApiResult.Error("Parse error") }
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    suspend fun toggleSportTeamFav(leaguePath: String, teamId: String): ApiResult<Boolean> =
        when (val r = getJson("stfav", mapOf("p" to leaguePath, "id" to teamId))) {
            is ApiResult.Ok -> ApiResult.Ok(JSONObject(r.data).optBoolean("f", false))
            is ApiResult.AuthError -> r
            is ApiResult.Error -> r
        }

    private fun parseItems(arr: JSONArray?, defaultKind: String): List<MediaItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            MediaItem(
                id = o.optString("id"),
                title = o.optString("t"),
                year = o.optInt("y", 0),
                quality = o.optString("q"),
                group = o.optString("g"),
                poster = o.optString("p"),
                rating = o.optDouble("r", 0.0),
                kind = defaultKind,
                isFav = o.optBoolean("f", false),
                nowPlaying = o.optString("np"),
                nowStart = o.optLong("ns", 0),
                nowEnd = o.optLong("ne", 0)
            )
        }
    }
}
