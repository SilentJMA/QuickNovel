package com.lagradost.quicknovel.ui.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NovelInfoModelTest {

    private fun kinds(chapters: Int?, read: Int, rating: Int?, views: Long?) =
        novelStats(chapters = chapters, readChapters = read, rating = rating, views = views)
            .map { it.kind }

    @Test
    fun noKnownValues_returnsEmptyList() {
        assertEquals(emptyList<NovelStat>(), novelStats(null, 0, null, null))
    }

    @Test
    fun chaptersOnly_returnsSingleChaptersStat() {
        assertEquals(
            listOf(NovelStat(NovelStatKind.Chapters, 120)),
            novelStats(120, 0, null, null),
        )
    }

    @Test
    fun readOnly_returnsSingleReadStat() {
        assertEquals(listOf(NovelStat(NovelStatKind.Read, 7)), novelStats(null, 7, null, null))
    }

    @Test
    fun ratingOnly_returnsSingleRatingStat() {
        assertEquals(listOf(NovelStat(NovelStatKind.Rating, 4)), novelStats(null, 0, 4, null))
    }

    @Test
    fun viewsOnly_returnsSingleViewsStat() {
        assertEquals(listOf(NovelStat(NovelStatKind.Views, 1_500)), novelStats(null, 0, null, 1_500L))
    }

    @Test
    fun allFourKnown_keepsFirstThreeInDeclarationOrder() {
        assertEquals(
            listOf(NovelStatKind.Chapters, NovelStatKind.Read, NovelStatKind.Rating),
            kinds(35, 12, 4, 1_500L),
        )
    }

    @Test
    fun allFourKnown_skipsNullRatingAndKeepsViews() {
        assertEquals(
            listOf(
                NovelStat(NovelStatKind.Chapters, 35),
                NovelStat(NovelStatKind.Read, 12),
                NovelStat(NovelStatKind.Views, 9_999),
            ),
            novelStats(35, 12, null, 9_999L),
        )
    }

    @Test
    fun statsOrder_isChaptersReadRatingViews() {
        assertEquals(
            listOf(NovelStatKind.Chapters, NovelStatKind.Read),
            kinds(10, 3, null, null),
        )
        assertEquals(
            listOf(NovelStatKind.Read, NovelStatKind.Rating),
            kinds(null, 3, 5, null),
        )
        assertEquals(
            listOf(NovelStatKind.Rating, NovelStatKind.Views),
            kinds(null, 0, 5, 88L),
        )
    }

    @Test
    fun zeroChapters_isSkipped() {
        assertEquals(listOf(NovelStatKind.Read), kinds(0, 2, null, null))
    }

    @Test
    fun zeroViews_isSkipped() {
        assertEquals(listOf(NovelStatKind.Rating), kinds(null, 0, 3, 0L))
    }

    @Test
    fun zeroRating_isSkipped() {
        assertEquals(listOf(NovelStatKind.Views), kinds(null, 0, 0, 40L))
    }

    @Test
    fun zeroCountsOnEveryInput_returnEmptyList() {
        assertEquals(emptyList<NovelStat>(), novelStats(0, 0, 0, 0L))
    }

    @Test
    fun negativeChapters_isSkipped() {
        assertEquals(emptyList<NovelStat>(), novelStats(-3, 0, null, null))
    }

    @Test
    fun readAction_atZero_isStream() {
        assertEquals(NovelReadAction.Stream, novelReadAction(0))
    }

    @Test
    fun readAction_atOne_isOffline() {
        assertEquals(NovelReadAction.Offline, novelReadAction(1))
    }

    @Test
    fun readAction_negative_behavesAsZero() {
        assertEquals(NovelReadAction.Stream, novelReadAction(-1))
    }

    @Test
    fun streamRow_hiddenAtZero() {
        assertFalse(showsStreamAction(0))
    }

    @Test
    fun streamRow_visibleAtOne() {
        assertTrue(showsStreamAction(1))
    }

    @Test
    fun streamRow_hiddenForNegative() {
        assertFalse(showsStreamAction(-1))
    }

    @Test
    fun download_activeWinsWithNullTotal() {
        assertEquals(
            NovelDownloadSummary(NovelDownloadPhase.Active, 3, null),
            novelDownloadSummary(completed = 3, total = null, active = true),
        )
    }

    @Test
    fun download_activeWinsAboveTotal() {
        assertEquals(
            NovelDownloadSummary(NovelDownloadPhase.Active, 12, 10),
            novelDownloadSummary(completed = 12, total = 10, active = true),
        )
    }

    @Test
    fun download_completeAtEquality() {
        assertEquals(
            NovelDownloadSummary(NovelDownloadPhase.Complete, 10, 10),
            novelDownloadSummary(completed = 10, total = 10, active = false),
        )
    }

    @Test
    fun download_completeAboveTotal() {
        assertEquals(
            NovelDownloadSummary(NovelDownloadPhase.Complete, 14, 10),
            novelDownloadSummary(completed = 14, total = 10, active = false),
        )
    }

    @Test
    fun download_partialBelowTotal() {
        assertEquals(
            NovelDownloadSummary(NovelDownloadPhase.Partial, 4, 10),
            novelDownloadSummary(completed = 4, total = 10, active = false),
        )
    }

    @Test
    fun download_hiddenAtZero() {
        assertEquals(
            NovelDownloadSummary(NovelDownloadPhase.Hidden, 0, 10),
            novelDownloadSummary(completed = 0, total = 10, active = false),
        )
    }

    @Test
    fun download_hiddenAtZeroWithNullTotal() {
        assertEquals(
            NovelDownloadSummary(NovelDownloadPhase.Hidden, 0, null),
            novelDownloadSummary(completed = 0, total = null, active = false),
        )
    }

    @Test
    fun download_zeroTotal_neverComplete() {
        assertEquals(
            NovelDownloadSummary(NovelDownloadPhase.Partial, 2, 0),
            novelDownloadSummary(completed = 2, total = 0, active = false),
        )
    }

    @Test
    fun download_zeroTotalAtZeroCompleted_isHidden() {
        assertEquals(
            NovelDownloadSummary(NovelDownloadPhase.Hidden, 0, 0),
            novelDownloadSummary(completed = 0, total = 0, active = false),
        )
    }

    @Test
    fun download_completedAboveTotal_isCompleteNotPartial() {
        val summary = novelDownloadSummary(completed = 20, total = 5, active = false)
        assertEquals(NovelDownloadPhase.Complete, summary.phase)
    }

    @Test
    fun download_bytesEchoedUnchanged() {
        val summary = novelDownloadSummary(completed = 0, total = null, active = false)
        assertEquals(0, summary.completed)
        assertEquals(null, summary.total)
    }
}
