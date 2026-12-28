package com.lagradost.quicknovel.ui.reader

import com.lagradost.quicknovel.ui.ScrollIndex

/**
 * Where the reader is and where it has been told to go.
 *
 * [anchor] is the page on screen. A rebuild reports it from the document the pager still holds,
 * which is the window being replaced, so a report can name a page the next document never draws.
 * [seek] is the page a chapter jump, a search hit or a chapter link asked for. The two are kept
 * apart because a jump waits for the window that carries its chapter: while it waits, position
 * reports arrive for the page being left, and none of them may cancel it. Only a document that
 * draws the jump's chapter settles it, through [carriesSeek] and [applied].
 */
internal data class ReaderPlace(
    val anchor: ScrollIndex? = null,
    val seek: ScrollIndex? = null,
) {
    /** Records the page on screen. A report never cancels a jump that has not been shown. */
    fun reported(at: ScrollIndex): ReaderPlace = copy(anchor = at)

    /** Asks for [target] next, replacing a jump that has not been shown yet. */
    fun requested(target: ScrollIndex?): ReaderPlace = copy(seek = target)

    /** The jump is on screen; the anchor names it from here. */
    fun applied(): ReaderPlace = copy(seek = null)

    /** Whether [document] draws the chapter the pending jump waits for. */
    fun carriesSeek(document: ReaderDocument): Boolean =
        seek?.let { document.indexOfPage(it.index, it.char) } != null

    /**
     * Whether a page reported from [chapter] belongs to the window the reader is leaving. The
     * pager keeps reporting the window it still holds until the jump's chapter arrives; that page
     * must not be taken as where the reader is, because re-centring the book on it drops the
     * window the jump waits for and the jump never happens.
     */
    fun isStaleReport(chapter: Int): Boolean = seek?.let { it.index != chapter } ?: false

    /** The page to show: a jump the document cannot place yet leaves the pager where it is. */
    fun pageFor(document: ReaderDocument, current: Int): Int =
        document.pageForAnchor(seek ?: anchor, current)
}
