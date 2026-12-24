package com.lagradost.quicknovel.ui.common

import java.util.BitSet
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LibraryFilterTest {

    @Test
    fun noFilters_returnsEveryItemInOrder() {
        val items = listOf(fresh("a"), started("b"), finished("c"))

        assertSame(items, applyLibraryFilters(items, emptySet()))
        assertEquals(
            emptyList<ImmutableSearchResponse>(),
            applyLibraryFilters(emptyList(), setOf(LibraryFilter.Downloaded)),
        )
    }

    @Test
    fun downloaded_keepsOnlyItemsWithDownloadState() {
        val items = listOf(
            fresh("plain"),
            fresh("offline", downloaded = true),
            started("offline-started", downloaded = true),
        )

        assertEquals(
            listOf("offline", "offline-started"),
            applyLibraryFilters(items, setOf(LibraryFilter.Downloaded)).map { it.name },
        )
    }

    @Test
    fun unread_keepsOnlyItemsWithNothingRead() {
        val items = listOf(
            fresh("untouched"),
            fresh("untouched-offline", downloaded = true),
            item("position-only", lastRead = 4),
            item("bitset-only", readChapters = 2),
        )

        assertEquals(
            listOf("untouched", "untouched-offline"),
            applyLibraryFilters(items, setOf(LibraryFilter.Unread)).map { it.name },
        )
    }

    @Test
    fun started_keepsOnlyItemsReadButNotFinished() {
        val items = listOf(
            fresh("untouched"),
            started("halfway"),
            item("partial-known", lastRead = 3, readChapters = 2, totalChapters = 10),
            finished("finished"),
        )

        assertEquals(
            listOf("halfway", "partial-known"),
            applyLibraryFilters(items, setOf(LibraryFilter.Started)).map { it.name },
        )
    }

    @Test
    fun twoFilters_areCombinedWithOr() {
        val items = listOf(fresh("untouched"), started("halfway"), finished("finished"))

        assertEquals(
            listOf("untouched", "halfway"),
            applyLibraryFilters(items, setOf(LibraryFilter.Unread, LibraryFilter.Started)).map { it.name },
        )
    }

    private fun fresh(name: String, downloaded: Boolean = false) = item(name, downloaded = downloaded)

    private fun started(name: String, downloaded: Boolean = false) = item(name, downloaded = downloaded, lastRead = 5)

    private fun finished(name: String) =
        item(name, lastRead = 3, readChapters = 3, totalChapters = 3)

    private fun item(
        name: String,
        downloaded: Boolean = false,
        lastRead: Int = 0,
        readChapters: Int = 0,
        totalChapters: Int? = null,
    ) = ImmutableSearchResponse(
        name = name,
        apiName = "Test",
        url = name,
        timeOfCached = 0L,
        lastChaptersRead = lastRead,
        chaptersRead = BitSet(readChapters).apply { set(0, readChapters) },
        downloadState = if (downloaded) {
            ImmutableDownloadState(downloadOffset = 0, downloadedChapters = BitSet())
        } else {
            null
        },
        loadData = totalChapters?.let { total ->
            ImmutableLoadData(
                related = null,
                status = null,
                chapters = persistentListOf(
                    *Array(total) { index ->
                        ImmutableChapterData(name = "$name $index", url = "$name/$index", index = index)
                    },
                ),
                views = null,
                peopleVoted = null,
                downloadLinks = null,
                downloadExtractLinks = null,
            )
        },
    )
}
