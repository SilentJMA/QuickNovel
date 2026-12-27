package com.lagradost.quicknovel.ui.common

import com.lagradost.quicknovel.ui.ReadType
import java.util.BitSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class LibraryFilterTest {

    @Test
    fun noFilters_returnsEveryItemInOrder() {
        val items = listOf(fresh("a"), item("b", readType = ReadType.READING), downloaded("c"))

        assertSame(items, applyLibraryFilters(items, emptySet()))
        assertEquals(
            emptyList<ImmutableSearchResponse>(),
            applyLibraryFilters(emptyList(), setOf(LibraryFilter.Downloads)),
        )
    }

    @Test
    fun downloads_keepsOnlyItemsWithDownloadState() {
        val items = listOf(
            fresh("plain"),
            downloaded("offline"),
            item("offline-reading", downloaded = true, readType = ReadType.READING),
        )

        assertEquals(
            listOf("offline", "offline-reading"),
            applyLibraryFilters(items, setOf(LibraryFilter.Downloads)).map { it.name },
        )
    }

    @Test
    fun bookmarked_keepsOnlyLibraryBookmarks() {
        val items = listOf(
            fresh("plain"),
            downloaded("plain-download"),
            item("planned", readType = ReadType.PLAN_TO_READ),
            item("offline-reading", downloaded = true, readType = ReadType.READING),
        )

        assertEquals(
            listOf("planned", "offline-reading"),
            applyLibraryFilters(items, setOf(LibraryFilter.Bookmarked)).map { it.name },
        )
    }

    @Test
    fun statusFilters_keepOnlyThatReadingStatus() {
        val items = listOf(
            fresh("untouched"),
            item("reading", readType = ReadType.READING),
            item("on-hold", readType = ReadType.ON_HOLD),
            item("planned", readType = ReadType.PLAN_TO_READ),
            item("completed", readType = ReadType.COMPLETED),
            item("dropped", readType = ReadType.DROPPED),
        )

        assertEquals(
            listOf("reading"),
            applyLibraryFilters(items, setOf(LibraryFilter.Reading)).map { it.name },
        )
        assertEquals(
            listOf("on-hold"),
            applyLibraryFilters(items, setOf(LibraryFilter.OnHold)).map { it.name },
        )
        assertEquals(
            listOf("planned"),
            applyLibraryFilters(items, setOf(LibraryFilter.PlanToRead)).map { it.name },
        )
        assertEquals(
            listOf("completed"),
            applyLibraryFilters(items, setOf(LibraryFilter.Completed)).map { it.name },
        )
    }

    @Test
    fun downloadedStatusItem_matchesBothDownloadsAndItsStatus() {
        val items = listOf(item("offline-completed", downloaded = true, readType = ReadType.COMPLETED))

        assertEquals(items, applyLibraryFilters(items, setOf(LibraryFilter.Downloads)))
        assertEquals(items, applyLibraryFilters(items, setOf(LibraryFilter.Completed)))
    }

    @Test
    fun twoFilters_areCombinedWithOr() {
        val items = listOf(
            fresh("untouched"),
            item("reading", readType = ReadType.READING),
            item("on-hold", readType = ReadType.ON_HOLD),
        )

        assertEquals(
            listOf("reading", "on-hold"),
            applyLibraryFilters(items, setOf(LibraryFilter.Reading, LibraryFilter.OnHold))
                .map { it.name },
        )
    }

    @Test
    fun fromName_readsStoredNamesAndIgnoresUnknownOnes() {
        LibraryFilter.entries.forEach { filter ->
            assertEquals(filter, LibraryFilter.fromName(filter.name))
        }

        assertNull(LibraryFilter.fromName("Unread"))
        assertNull(LibraryFilter.fromName(""))
    }

    private fun fresh(name: String) = item(name)

    private fun downloaded(name: String) = item(name, downloaded = true)

    private fun item(
        name: String,
        downloaded: Boolean = false,
        readType: ReadType? = null,
    ) = ImmutableSearchResponse(
        name = name,
        apiName = "Test",
        url = name,
        timeOfCached = 0L,
        lastChaptersRead = 0,
        chaptersRead = BitSet(),
        downloadState = if (downloaded) {
            ImmutableDownloadState(downloadOffset = 0, downloadedChapters = BitSet())
        } else {
            null
        },
        readType = readType,
    )
}
