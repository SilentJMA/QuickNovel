package com.lagradost.quicknovel.ui.download

import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.quicknovel.BookDownloader2Helper.IMPORT_SOURCE
import com.lagradost.quicknovel.BookDownloader2Helper.IMPORT_SOURCE_PDF
import com.lagradost.quicknovel.DownloadState
import com.lagradost.quicknovel.SlopStatus

data class DownloadData(
    @JsonProperty("source")
    val source: String,
    @JsonProperty("name")
    val name: String,
    @JsonProperty("author")
    val author: String?,
    @JsonProperty("posterUrl")
    val posterUrl: String?,
    //RATING IS FROM 0-100
    @JsonProperty("rating")
    val rating: Int?,
    @JsonProperty("peopleVoted")
    val peopleVoted: Int?,
    @JsonProperty("views")
    val views: Int?,
    @JsonProperty("synopsis")
    val synopsis: String?,
    @JsonProperty("tags")
    val tags: List<String>?,
    @JsonProperty("contentWarnings")
    val contentWarnings: List<String>?,
    @JsonProperty("genre")
    val genre: List<String>?,
    @JsonProperty("slopStatus")
    val slopStatus: SlopStatus?,
    @JsonProperty("apiName")
    val apiName: String,
    /** Unix time ms, downloaded update check */
    @JsonProperty("lastUpdated")
    val lastUpdated: Long?,
    /** Unix time ms, last chapter downloaded */
    @JsonProperty("lastDownloaded")
    val lastDownloaded: Long?,
    @JsonProperty("posterHeaders")
    val posterHeaders: Map<String, String>? = null,
)

data class DownloadDataLoaded(
    val source: String,
    val name: String,
    val author: String?,
    val posterUrl: String?,
    //RATING IS FROM 0-100
    val rating: Int?,
    val peopleVoted: Int?,
    val views: Int?,
    val synopsis: String?,
    val tags: List<String>?,
    val apiName: String,
    val downloadedCount: Long,
    val downloadedTotal: Long,
    val ETA: String,
    val state: DownloadState,
    val id: Int,
    val generating: Boolean,
    val lastUpdated: Long?,
    val lastDownloaded: Long?,
) {
    val isImported: Boolean get() = (apiName == IMPORT_SOURCE || apiName == IMPORT_SOURCE_PDF)
}
