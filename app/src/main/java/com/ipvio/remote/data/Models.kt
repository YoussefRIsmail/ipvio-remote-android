package com.ipvio.remote.data

enum class ThemeMode(val id: String) {
    CINEMA_MIDNIGHT("cinema"),
    AMOLED_BLACK("amoled"),
    EMERALD_PULSE("emerald"),
    CLEAN_DAYLIGHT("light");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id } ?: CINEMA_MIDNIGHT
    }
}

enum class AppLang(val code: String, val nativeName: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    EN("en", "English", false),
    DE("de", "Deutsch", false),
    TR("tr", "Türkçe", false),
    FR("fr", "Français", false),
    ES("es", "Español", false);

    companion object {
        fun fromCode(code: String?) = entries.firstOrNull { it.code == code } ?: AR
    }
}

data class TvDevice(
    val host: String,
    val port: Int,
    val name: String = "IPVIO TV",
    val code: String = "",
    val primaryPlaylistUrlHost: String = "",
    val primaryPlaylistIndex: Int = -1
) {
    val baseUrl: String get() = "http://$host:$port"
    val id: String get() = "$host:$port"
}

data class DiscoveredTv(
    val host: String,
    val port: Int,
    val latencyMs: Long
) {
    val id: String get() = "$host:$port"
    val baseUrl: String get() = "http://$host:$port"
}

data class PlayerState(
    val active: Boolean = false,
    val title: String = "",
    val playing: Boolean = false,
    val posSec: Long = 0,
    val durSec: Long = 0,
    val live: Boolean = false
)

data class PlaylistItem(
    val index: Int,
    val name: String,
    val host: String,
    val activeOnTv: Boolean,
    val isXtream: Boolean = false,
    val server: String = "",
    val user: String = ""
)

data class MediaItem(
    val id: String,
    val title: String,
    val year: Int = 0,
    val quality: String = "",
    val group: String = "",
    val poster: String = "",
    val rating: Double = 0.0,
    val kind: String = "m", // m, s, l
    val isFav: Boolean = false,
    val nowPlaying: String = "",
    val nowStart: Long = 0,
    val nowEnd: Long = 0
)

data class ProgHit(
    val channelId: String,
    val channelName: String,
    val title: String,
    val start: Long,
    val end: Long
)

data class ResumeItem(
    val id: String,
    val title: String,
    val kind: String,
    val season: Int,
    val episode: Int,
    val pct: Int,
    val poster: String = ""
)

data class EpisodeItem(
    val season: Int,
    val num: Int,
    val title: String
)

data class CategoryItem(
    val group: String,
    val count: Int = 0,
    val label: String = "",
    val hidden: Boolean = false,
    val fav: Boolean = false,
    val isGenre: Boolean = false
)

data class TitleInfo(
    val id: String,
    val title: String,
    val kind: String,
    val year: Int,
    val poster: String,
    val backdrop: String,
    val overview: String,
    val rating: Double,
    val genres: List<String>,
    val runtime: Int,
    val pct: Int,
    val season: Int,
    val ep: Int
)

data class SportGame(
    val key: String,
    val league: String,
    val title: String,
    val home: String,
    val away: String,
    val homeScore: String,
    val awayScore: String,
    val state: Int, // 0 upcoming, 1 live, 2 finished
    val detail: String,
    val startSec: Long,
    val watchable: Boolean,
    val fav: Boolean,
    val pinned: Boolean
)

data class SportLeague(
    val path: String,
    val name: String
)

data class SportTeam(
    val id: String,
    val name: String,
    val fav: Boolean
)

data class TvLang(
    val code: String,
    val name: String
)

data class ParentalState(
    val pinSet: Boolean = false,
    val hideAdult: Boolean = true
)

sealed class ApiResult<out T> {
    data class Ok<T>(val data: T) : ApiResult<T>()
    data class AuthError(val locked: Boolean = false) : ApiResult<Nothing>()
    data class Error(val message: String, val code: Int = -1) : ApiResult<Nothing>()
}
