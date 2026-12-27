package com.lagradost.quicknovel.ui.result

enum class NovelStatKind { Chapters, Read, Rating, Views }

data class NovelStat(val kind: NovelStatKind, val value: Int)

fun novelStats(chapters: Int?, readChapters: Int, rating: Int?, views: Long?): List<NovelStat> =
    buildList {
        if (chapters != null && chapters > 0) add(NovelStat(NovelStatKind.Chapters, chapters))
        if (readChapters > 0) add(NovelStat(NovelStatKind.Read, readChapters))
        if (rating != null && rating > 0) add(NovelStat(NovelStatKind.Rating, rating))
        if (views != null && views > 0) add(NovelStat(NovelStatKind.Views, views.toInt()))
    }.take(3)

enum class NovelReadAction { Offline, Stream }

fun novelReadAction(offlineChapters: Int): NovelReadAction =
    if (offlineChapters > 0) NovelReadAction.Offline else NovelReadAction.Stream

fun showsStreamAction(offlineChapters: Int): Boolean = offlineChapters > 0

enum class NovelDownloadPhase { Hidden, Active, Partial, Complete }

data class NovelDownloadSummary(
    val phase: NovelDownloadPhase,
    val completed: Int,
    val total: Int?
)

fun novelDownloadSummary(completed: Int, total: Int?, active: Boolean): NovelDownloadSummary {
    val phase = when {
        active -> NovelDownloadPhase.Active
        total != null && total > 0 && completed >= total -> NovelDownloadPhase.Complete
        completed > 0 -> NovelDownloadPhase.Partial
        else -> NovelDownloadPhase.Hidden
    }
    return NovelDownloadSummary(phase, completed, total)
}
