package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class XtreamLoginResponse(
    @Json(name = "user_info") val userInfo: UserInfo? = null,
    @Json(name = "server_info") val serverInfo: ServerInfo? = null
)

@JsonClass(generateAdapter = true)
data class UserInfo(
    @Json(name = "username") val username: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "exp_date") val expDate: String? = null, // Unix timestamp as string, or "null"
    @Json(name = "is_trial") val isTrial: Any? = null,
    @Json(name = "active_cons") val activeCons: Any? = null,
    @Json(name = "max_connections") val maxConnections: Any? = null,
    @Json(name = "allowed_output_formats") val allowedFormats: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class ServerInfo(
    @Json(name = "url") val url: String? = null,
    @Json(name = "port") val port: String? = null,
    @Json(name = "server_protocol") val protocol: String? = null,
    @Json(name = "timezone") val timezone: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamCategory(
    @Json(name = "category_id") val categoryId: String = "",
    @Json(name = "category_name") val categoryName: String = "",
    @Json(name = "parent_id") val parentId: Int? = 0
)

@JsonClass(generateAdapter = true)
data class XtreamLiveStream(
    @Json(name = "num") val num: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "stream_id") val streamId: Int = 0,
    @Json(name = "stream_icon") val streamIcon: String? = null,
    @Json(name = "category_id") val categoryId: String? = null,
    @Json(name = "epg_channel_id") val epgChannelId: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamVodStream(
    @Json(name = "num") val num: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "stream_id") val streamId: Int = 0,
    @Json(name = "stream_icon") val streamIcon: String? = null,
    @Json(name = "category_id") val categoryId: String? = null,
    @Json(name = "rating") val rating: String? = null,
    @Json(name = "container_extension") val containerExtension: String? = "mp4",
    @Json(name = "added") val added: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamSeries(
    @Json(name = "num") val num: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "series_id") val seriesId: Int = 0,
    @Json(name = "cover") val cover: String? = null,
    @Json(name = "category_id") val categoryId: String? = null,
    @Json(name = "rating") val rating: String? = null,
    @Json(name = "releaseDate") val releaseDate: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamSeriesInfoResponse(
    @Json(name = "seasons") val seasons: List<XtreamSeason>? = null,
    @Json(name = "episodes") val episodes: Map<String, List<XtreamEpisode>>? = null
)

@JsonClass(generateAdapter = true)
data class XtreamSeason(
    @Json(name = "air_date") val airDate: String? = null,
    @Json(name = "episode_count") val episodeCount: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "season_number") val seasonNumber: Int? = null
)

@JsonClass(generateAdapter = true)
data class XtreamEpisode(
    @Json(name = "id") val id: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "container_extension") val containerExtension: String? = "mp4",
    @Json(name = "season") val season: Int? = null,
    @Json(name = "episode_num") val episodeNum: Int? = null,
    @Json(name = "stream_id") val streamId: Int? = null
)
