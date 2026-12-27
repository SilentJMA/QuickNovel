package com.lagradost.quicknovel.ui.common

import androidx.annotation.StringRes
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ui.ReadType

enum class LibraryFilter(@StringRes val label: Int) {
    Downloads(R.string.library_filter_downloads),
    Bookmarked(R.string.library_filter_bookmarked),
    Reading(R.string.type_reading),
    OnHold(R.string.type_on_hold),
    PlanToRead(R.string.type_plan_to_read),
    Completed(R.string.type_completed);

    companion object {
        fun fromName(name: String): LibraryFilter? = entries.find { filter -> filter.name == name }
    }
}

fun LibraryFilter.matches(item: ImmutableSearchResponse): Boolean = when (this) {
    LibraryFilter.Downloads -> item.downloadState != null
    /** Every library bookmark carries a reading status; a plain download does not. */
    LibraryFilter.Bookmarked -> item.readType != null
    LibraryFilter.Reading -> item.readType == ReadType.READING
    LibraryFilter.OnHold -> item.readType == ReadType.ON_HOLD
    LibraryFilter.PlanToRead -> item.readType == ReadType.PLAN_TO_READ
    LibraryFilter.Completed -> item.readType == ReadType.COMPLETED
}

fun applyLibraryFilters(
    items: List<ImmutableSearchResponse>,
    filters: Set<LibraryFilter>,
): List<ImmutableSearchResponse> = if (filters.isEmpty()) {
    items
} else {
    items.filter { item -> filters.any { filter -> filter.matches(item) } }
}
