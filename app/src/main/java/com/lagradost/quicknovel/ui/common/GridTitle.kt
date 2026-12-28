package com.lagradost.quicknovel.ui.common

/**
 * The label a grid cover carries underneath it: the novel's name trimmed, with every inner run of
 * whitespace folded into a single space, or null when the name holds nothing to show.
 *
 * Null is the signal for the grid to draw no label at all, so an item without a usable name keeps
 * its cover height and gains no empty line. A long name comes back whole; fitting it into two
 * lines is the text layout's job, not this decision's.
 */
fun gridTitle(name: String?): String? {
    val title = name?.trim().orEmpty()
    return title.replace(whitespaceRun, " ").takeIf { it.isNotEmpty() }
}

private val whitespaceRun = Regex("\\s+")
