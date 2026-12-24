package com.lagradost.quicknovel.ui.updates

import com.lagradost.quicknovel.downloader.BookDownloadStatus
import com.lagradost.quicknovel.ui.common.ImmutableDownloadState
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import java.util.BitSet
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesModelTest {

    @Test
    fun emptyInput_yieldsEmptyBuckets() {
        val buckets = buildUpdatesBuckets(emptyList(), NOW_MS, UTC)

        assertTrue(buckets.isEmpty)
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.queue)
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.today)
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.yesterday)
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.earlier)

        val untracked = listOf(item("plain", tracked = false, downloadedAt = TODAY_NOON))
        assertTrue(buildUpdatesBuckets(untracked, NOW_MS, UTC).isEmpty)
    }

    @Test
    fun missingEpubSizeYieldsZero() {
        assertEquals(0, newChapterCount(item("never-opened", chaptersDownloaded = 3, epubSize = null)))
        assertEquals(3, newChapterCount(item("caught-up", chaptersDownloaded = 5, epubSize = 2)))
        assertEquals(0, newChapterCount(item("stale-epub", chaptersDownloaded = 2, epubSize = 5)))
        assertEquals(0, newChapterCount(item("untracked", tracked = false, epubSize = 2)))
    }

    @Test
    fun zeroEpubSizeYieldsZero() {
        assertEquals(0, newChapterCount(item("no-epub-yet", chaptersDownloaded = 3, epubSize = 0)))
        assertEquals(0, newChapterCount(item("negative-epub", chaptersDownloaded = 3, epubSize = -1)))
    }

    @Test
    fun pendingChaptersWithIdleStatusIsQueued() {
        val pendingIdle = item("pending-idle", status = BookDownloadStatus.Idle, pending = 2)
        val running = item("running", status = BookDownloadStatus.Downloading)
        val idleSettled = item("idle-settled", status = BookDownloadStatus.Idle, downloadedAt = TODAY_NOON)

        assertTrue(isQueued(pendingIdle))
        assertTrue(isQueued(running))
        assertFalse(isQueued(idleSettled))
        assertFalse(isQueued(item("untracked", tracked = false, status = BookDownloadStatus.Downloading)))

        val buckets = buildUpdatesBuckets(listOf(pendingIdle, running, idleSettled), NOW_MS, UTC)
        assertEquals(listOf("running", "pending-idle"), buckets.queue.map { it.name })
        assertEquals(listOf("idle-settled"), buckets.today.map { it.name })
    }

    @Test
    fun pendingStatusIsQueued() {
        val pending = item("pending", status = BookDownloadStatus.Pending, downloadedAt = TODAY_NOON)

        assertTrue(isQueued(pending))

        val buckets = buildUpdatesBuckets(listOf(pending), NOW_MS, UTC)
        assertEquals(listOf("pending"), buckets.queue.map { it.name })
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.today)
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.yesterday)
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.earlier)
    }

    @Test
    fun downloadedChapters_bucketIntoTodayYesterdayEarlier() {
        val buckets = buildUpdatesBuckets(
            listOf(
                item("today", downloadedAt = TODAY_NOON),
                item("yesterday", downloadedAt = YESTERDAY_AFTERNOON),
                item("earlier", downloadedAt = LONG_AGO),
                item("never", downloadedAt = null),
            ),
            NOW_MS,
            UTC,
        )

        assertEquals(listOf("today"), buckets.today.map { it.name })
        assertEquals(listOf("yesterday"), buckets.yesterday.map { it.name })
        assertEquals(listOf("earlier", "never"), buckets.earlier.map { it.name })
        assertTrue(buckets.queue.isEmpty())
        assertFalse(buckets.isEmpty)
    }

    @Test
    fun noNewChaptersIsNotListed() {
        val covered = item("covered", chaptersDownloaded = 3, epubSize = 3, downloadedAt = TODAY_NOON)
        val gained = item("gained", downloadedAt = TODAY_NOON)

        val buckets = buildUpdatesBuckets(listOf(covered, gained), NOW_MS, UTC)

        assertEquals(listOf("gained"), buckets.today.map { it.name })
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.yesterday)
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.earlier)
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.queue)
    }

    @Test
    fun chapterAtLastMinuteOfYesterdayStaysYesterday() {
        val buckets = buildUpdatesBuckets(
            listOf(
                item("last-minute", downloadedAt = utcMs(2026, 12, 23, 23, 59)),
                item("after-midnight", downloadedAt = utcMs(2026, 12, 24, 0, 1)),
            ),
            utcMs(2026, 12, 24, 0, 5),
            UTC,
        )

        assertEquals(listOf("last-minute"), buckets.yesterday.map { it.name })
        assertEquals(listOf("after-midnight"), buckets.today.map { it.name })
    }

    @Test
    fun lateNightChapterStaysYesterdayOutsideUtc() {
        val zone = TimeZone.getTimeZone("Asia/Kolkata")
        val buckets = buildUpdatesBuckets(
            listOf(
                item("last-minute", downloadedAt = ms(zone, 2026, 12, 23, 23, 59)),
                item("after-midnight", downloadedAt = ms(zone, 2026, 12, 24, 0, 1)),
            ),
            ms(zone, 2026, 12, 24, 0, 5),
            zone,
        )

        assertEquals(listOf("last-minute"), buckets.yesterday.map { it.name })
        assertEquals(listOf("after-midnight"), buckets.today.map { it.name })
    }

    @Test
    fun queuedItemIsNotRepeatedInDateBuckets() {
        val buckets = buildUpdatesBuckets(
            listOf(
                item("queued", status = BookDownloadStatus.Downloading, downloadedAt = TODAY_NOON),
                item("settled", downloadedAt = TODAY_NOON),
            ),
            NOW_MS,
            UTC,
        )

        assertEquals(listOf("queued"), buckets.queue.map { it.name })
        assertEquals(listOf("settled"), buckets.today.map { it.name })
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.yesterday)
        assertEquals(emptyList<ImmutableSearchResponse>(), buckets.earlier)
    }

    @Test
    fun insideBucket_newestFirstThenByName() {
        val buckets = buildUpdatesBuckets(
            listOf(
                item("b", downloadedAt = TODAY_NOON),
                item("a", downloadedAt = TODAY_NOON),
                item("z", downloadedAt = TODAY_NOON + 60_000L),
            ),
            NOW_MS,
            UTC,
        )

        assertEquals(listOf("z", "a", "b"), buckets.today.map { it.name })
    }

    private fun item(
        name: String,
        tracked: Boolean = true,
        status: BookDownloadStatus = BookDownloadStatus.Idle,
        chaptersDownloaded: Int = 5,
        pending: Int = 0,
        downloadedAt: Long? = null,
        epubSize: Int? = 2,
    ) = ImmutableSearchResponse(
        name = name,
        apiName = "Test",
        url = name,
        timeOfCached = 0L,
        timeOfChapterDownloaded = downloadedAt,
        epubSize = epubSize,
        lastChaptersRead = 0,
        chaptersRead = BitSet(),
        downloadState = if (tracked) {
            ImmutableDownloadState(
                downloadOffset = 0,
                downloadedChapters = BitSet(chaptersDownloaded).apply { set(0, chaptersDownloaded) },
                pendingChapters = BitSet(pending).apply { set(0, pending) },
                downloadStatus = status,
            )
        } else {
            null
        },
    )

    private companion object {
        val UTC: TimeZone = TimeZone.getTimeZone("UTC")
        val NOW_MS = utcMs(2026, 12, 24, 12, 0)
        val TODAY_NOON = utcMs(2026, 12, 24, 9, 0)
        val YESTERDAY_AFTERNOON = utcMs(2026, 12, 23, 14, 0)
        val LONG_AGO = utcMs(2026, 12, 20, 10, 0)

        fun utcMs(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
            ms(UTC, year, month, day, hour, minute)

        fun ms(zone: TimeZone, year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
            Calendar.getInstance(zone).apply {
                clear()
                set(year, month - 1, day, hour, minute, 0)
            }.timeInMillis
    }
}
