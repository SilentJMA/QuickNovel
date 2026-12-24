package com.lagradost.quicknovel.ui.common

enum class LibraryFilter {
    Downloaded,
    Unread,
    Started,
}

fun LibraryFilter.matches(item: ImmutableSearchResponse): Boolean = when (this) {
    LibraryFilter.Downloaded -> item.downloadState != null
    LibraryFilter.Unread -> item.lastChaptersRead == 0 && !item.hasReadChapters()
    LibraryFilter.Started -> item.lastChaptersRead > 0 && !item.isFinished()
}

fun applyLibraryFilters(
    items: List<ImmutableSearchResponse>,
    filters: Set<LibraryFilter>,
): List<ImmutableSearchResponse> = if (filters.isEmpty()) {
    items
} else {
    items.filter { item -> filters.any { filter -> filter.matches(item) } }
}

private fun ImmutableSearchResponse.hasReadChapters(): Boolean = (chaptersRead?.cardinality() ?: 0) > 0

private fun ImmutableSearchResponse.isFinished(): Boolean {
    val total = chapters?.takeIf { it > 0 } ?: return false
    val read = chaptersRead ?: return false
    return read.nextClearBit(0) >= total
}
