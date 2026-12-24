package com.lagradost.quicknovel.ui.updates

import com.lagradost.quicknovel.downloader.BookDownloadStatus
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import java.util.Calendar
import java.util.TimeZone

data class UpdatesBuckets(
    val queue: List<ImmutableSearchResponse>,
    val today: List<ImmutableSearchResponse>,
    val yesterday: List<ImmutableSearchResponse>,
    val earlier: List<ImmutableSearchResponse>,
) {
    val isEmpty: Boolean
        get() = queue.isEmpty() && today.isEmpty() && yesterday.isEmpty() && earlier.isEmpty()
}

private val queuedStatuses = listOf(
    BookDownloadStatus.Downloading,
    BookDownloadStatus.Pending,
    BookDownloadStatus.Paused,
    BookDownloadStatus.Stopped,
    BookDownloadStatus.Failed,
)

private val queueOrder: Comparator<ImmutableSearchResponse> =
    compareBy<ImmutableSearchResponse> { item ->
        val status = item.downloadState?.downloadStatus
        queuedStatuses.indexOf(status).let { rank -> if (rank < 0) queuedStatuses.size else rank }
    }.thenBy { it.name }

private val newestFirst: Comparator<ImmutableSearchResponse> =
    compareByDescending<ImmutableSearchResponse> { item ->
        item.timeOfChapterDownloaded ?: Long.MIN_VALUE
    }.thenBy { it.name }

fun isQueued(item: ImmutableSearchResponse): Boolean {
    val state = item.downloadState ?: return false
    return state.downloadStatus in queuedStatuses || state.pendingChapters.cardinality() > 0
}

fun newChapterCount(item: ImmutableSearchResponse): Int {
    val state = item.downloadState ?: return 0
    val alreadyDelivered = item.epubSize?.takeIf { it > 0 } ?: return 0
    return (state.totalDownloadedAfterOffset - alreadyDelivered).coerceAtLeast(0)
}

fun buildUpdatesBuckets(
    items: List<ImmutableSearchResponse>,
    nowMs: Long,
    zone: TimeZone = TimeZone.getDefault(),
): UpdatesBuckets {
    val todayStart = startOfDay(nowMs, zone)
    val yesterdayStart = Calendar.getInstance(zone).apply {
        timeInMillis = todayStart
        add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis

    val tracked = items.filter { it.downloadState != null }
    val announced = tracked.filterNot(::isQueued).filter { newChapterCount(it) > 0 }

    return UpdatesBuckets(
        queue = tracked.filter(::isQueued).sortedWith(queueOrder),
        today = announced.filter { it.arrivedAtOrAfter(todayStart) }.sortedWith(newestFirst),
        yesterday = announced
            .filter { it.arrivedAtOrAfter(yesterdayStart) && !it.arrivedAtOrAfter(todayStart) }
            .sortedWith(newestFirst),
        earlier = announced.filterNot { it.arrivedAtOrAfter(yesterdayStart) }.sortedWith(newestFirst),
    )
}

private fun startOfDay(nowMs: Long, zone: TimeZone): Long = Calendar.getInstance(zone).apply {
    timeInMillis = nowMs
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun ImmutableSearchResponse.arrivedAtOrAfter(threshold: Long): Boolean =
    timeOfChapterDownloaded?.let { it >= threshold } ?: false
