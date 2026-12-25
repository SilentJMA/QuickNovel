package com.lagradost.quicknovel.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.compose.RoundedShape
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.reader.chapters.ChapterFilter
import com.lagradost.quicknovel.reader.chapters.ChapterRow
import com.mihon.material.padding

internal data class ReaderChapterUi(
    val rows: List<ChapterRow>,
    val offset: Int,
    val currentIndex: Int,
    val filter: ChapterFilter,
    val query: String,
)

internal data class ReaderChapterActions(
    val onFilter: (ChapterFilter) -> Unit,
    val onQuery: (String) -> Unit,
    val onOpen: (ChapterRow) -> Unit,
    val onBookmark: (ChapterRow) -> Unit,
    val onRead: (ChapterRow) -> Unit,
    val onExport: () -> Unit,
)

internal val ChapterFilter.labelRes: Int
    get() = when (this) {
        ChapterFilter.All -> R.string.chapter_filter_all
        ChapterFilter.Unread -> R.string.chapter_filter_unread
        ChapterFilter.Read -> R.string.chapter_state_read
        ChapterFilter.Bookmarked -> R.string.chapter_filter_bookmarked
        ChapterFilter.Downloaded -> R.string.chapter_filter_downloaded
    }

private val ChapterFilter.offered: Boolean
    get() = this != ChapterFilter.Read

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderChapterSheet(
    ui: ReaderChapterUi,
    actions: ReaderChapterActions,
    onDismiss: () -> Unit,
) {
    val listState = rememberLazyListState()
    var centred by remember { mutableStateOf(false) }

    LaunchedEffect(ui.rows, ui.offset, ui.currentIndex) {
        if (centred) return@LaunchedEffect
        val position = ui.rows.indexOfFirst { it.index == ui.offset + ui.currentIndex }
        if (position < 0) return@LaunchedEffect
        listState.scrollToItem(position)
        centred = true
    }

    ModalBottomSheet(
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        onDismissRequest = onDismiss,
        dragHandle = {},
        shape = RectangleShape,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            ReaderChapterHeader(actions.onExport)
            ReaderChapterFilters(ui.filter, actions.onFilter)
            OutlinedTextField(
                value = ui.query,
                onValueChange = actions.onQuery,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.chapter_filter_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MaterialTheme.padding.medium),
            )
            if (ui.rows.isEmpty()) {
                Text(
                    text = emptyMessage(ui),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(MaterialTheme.padding.medium),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 480.dp),
                ) {
                    items(ui.rows, key = { row -> row.index }) { row ->
                        ReaderChapterEntry(
                            row = row,
                            current = row.index == ui.offset + ui.currentIndex,
                            onOpen = { actions.onOpen(row) },
                            onBookmark = { actions.onBookmark(row) },
                            onRead = { actions.onRead(row) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderChapterHeader(onExport: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = MaterialTheme.padding.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.chapter_sheet_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onExport) {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_open_in_new_24),
                contentDescription = stringResource(R.string.chapter_open_external),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun ReaderChapterFilters(
    selected: ChapterFilter,
    onFilter: (ChapterFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.padding.medium),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        ChapterFilter.entries.filter { it.offered }.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onFilter(filter) },
                label = { Text(stringResource(filter.labelRes)) },
            )
        }
    }
}

@Composable
private fun ReaderChapterEntry(
    row: ChapterRow,
    current: Boolean,
    onOpen: () -> Unit,
    onBookmark: () -> Unit,
    onRead: () -> Unit,
) {
    val title = if (row.title.isBlank()) {
        stringResource(R.string.chapter_untitled, row.index + 1)
    } else {
        row.title
    }
    val state = stringResource(
        if (row.read) R.string.chapter_state_read else R.string.chapter_state_unread
    )
    val description = listOfNotNull(
        title,
        state,
        if (row.bookmarked) stringResource(R.string.chapter_state_bookmarked) else null,
        if (!row.available) stringResource(R.string.chapter_not_downloaded) else null,
    ).joinToString(", ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = row.openable, onClick = onOpen)
            .semantics { contentDescription = description }
            .padding(start = MaterialTheme.padding.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(28.dp)
                .background(
                    if (current) MaterialTheme.colorScheme.primary else Color.Transparent,
                    RoundedShape(),
                ),
        )
        Spacer(Modifier.width(MaterialTheme.padding.small))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                color = if (row.read) {
                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!row.available) {
                Text(
                    text = stringResource(R.string.chapter_not_downloaded),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                )
            }
        }
        ReaderChapterToggle(
            icon = if (row.bookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark_outline,
            description = if (row.bookmarked) R.string.chapter_bookmark_remove else R.string.chapter_bookmark_add,
            active = row.bookmarked,
            onClick = onBookmark,
        )
        ReaderChapterToggle(
            icon = R.drawable.ic_check_24,
            description = if (row.read) R.string.chapter_mark_unread else R.string.chapter_mark_read,
            active = row.read,
            onClick = onRead,
        )
    }
}

@Composable
private fun ReaderChapterToggle(
    icon: Int,
    description: Int,
    active: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(description),
            tint = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            },
        )
    }
}

@Composable
private fun emptyMessage(ui: ReaderChapterUi): String {
    val query = ui.query.trim()
    return if (query.isEmpty()) {
        stringResource(R.string.chapter_empty_filter, stringResource(ui.filter.labelRes))
    } else {
        stringResource(R.string.chapter_empty_search, query)
    }
}
