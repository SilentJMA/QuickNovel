package com.lagradost.quicknovel.ui.updates

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.lagradost.cloudstream4.compose.Screen
import com.lagradost.cloudstream4.compose.rounded
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.downloader.BookAction
import com.lagradost.quicknovel.downloader.BookDownloadStatus
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import com.mihon.material.padding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

object UpdatesScreen : Screen {
    @Composable
    override fun Content() {
        val viewModel = viewModel<UpdatesViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        UpdatesScreen(state = state, action = viewModel::onAction)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
    state: UpdatesPageState,
    action: (UpdatesPageAction) -> Unit,
) {
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_updates)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                action(UpdatesPageAction.Reload)
                scope.launch {
                    delay(200.milliseconds)
                    refreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            when {
                state.isLoading -> UpdatesLoading()
                state.buckets.isEmpty -> UpdatesEmpty()
                else -> UpdatesFeed(buckets = state.buckets, action = action)
            }
        }
    }
}

@Composable
private fun UpdatesPlaceholder(content: @Composable () -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Box(
                modifier = Modifier.fillParentMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}

@Composable
private fun UpdatesLoading() {
    UpdatesPlaceholder {
        CircularProgressIndicator()
    }
}

@Composable
private fun UpdatesEmpty() {
    UpdatesPlaceholder {
        Text(
            text = stringResource(R.string.updates_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(MaterialTheme.padding.large)
        )
    }
}

@Composable
private fun UpdatesFeed(
    buckets: UpdatesBuckets,
    action: (UpdatesPageAction) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = MaterialTheme.padding.medium)
    ) {
        updatesSection(R.string.updates_queue, buckets.queue) { item ->
            UpdatesQueueRow(item, action)
        }
        updatesSection(R.string.updates_today, buckets.today) { item ->
            UpdatesChapterRow(item, action)
        }
        updatesSection(R.string.updates_yesterday, buckets.yesterday) { item ->
            UpdatesChapterRow(item, action)
        }
        updatesSection(R.string.updates_earlier, buckets.earlier) { item ->
            UpdatesChapterRow(item, action)
        }
    }
}

private fun LazyListScope.updatesSection(
    @StringRes title: Int,
    section: List<ImmutableSearchResponse>,
    row: @Composable (ImmutableSearchResponse) -> Unit,
) {
    if (section.isEmpty()) return
    item { UpdatesSectionHeader(title) }
    items(section) { item -> row(item) }
}

@Composable
private fun UpdatesSectionHeader(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(
            start = MaterialTheme.padding.medium,
            end = MaterialTheme.padding.medium,
            top = MaterialTheme.padding.medium,
            bottom = MaterialTheme.padding.extraSmall
        )
    )
}

@Composable
private fun UpdatesChapterRow(
    item: ImmutableSearchResponse,
    action: (UpdatesPageAction) -> Unit,
) {
    UpdatesRow(
        item = item,
        supporting = stringResource(R.string.updates_new_chapters, newChapterCount(item)),
        onRead = { action(UpdatesPageAction.Read(item)) }
    )
}

@Composable
private fun UpdatesQueueRow(
    item: ImmutableSearchResponse,
    action: (UpdatesPageAction) -> Unit,
) {
    val downloaded = item.downloadState?.totalDownloadedAfterOffset ?: 0
    val total = item.chapters ?: downloaded
    UpdatesRow(
        item = item,
        supporting = stringResource(R.string.updates_queue_progress, downloaded, total),
        onRead = { action(UpdatesPageAction.Read(item)) }
    ) {
        UpdatesQueueControls(item, action)
    }
}

@Composable
private fun UpdatesRow(
    item: ImmutableSearchResponse,
    supporting: String,
    onRead: () -> Unit,
    controls: @Composable RowScope.() -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = stringResource(R.string.read),
                onClick = onRead
            )
            .padding(
                start = MaterialTheme.padding.medium,
                end = MaterialTheme.padding.extraSmall,
                top = MaterialTheme.padding.small,
                bottom = MaterialTheme.padding.small
            )
    ) {
        UpdatesCover(item)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = MaterialTheme.padding.medium)
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        controls()
    }
}

@Composable
private fun UpdatesCover(item: ImmutableSearchResponse) {
    Box(
        modifier = Modifier
            .width(45.dp)
            .height(64.dp)
            .rounded()
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
        AsyncImage(
            model = item.imageRequest(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun UpdatesQueueControls(
    item: ImmutableSearchResponse,
    action: (UpdatesPageAction) -> Unit,
) {
    val status = item.downloadState?.downloadStatus
    val canPause = status == BookDownloadStatus.Downloading || status == BookDownloadStatus.Pending
    IconButton(
        onClick = {
            action(
                UpdatesPageAction.Control(
                    item,
                    if (canPause) BookAction.Pause else BookAction.Resume
                )
            )
        }
    ) {
        Icon(
            painter = painterResource(
                if (canPause) R.drawable.ic_baseline_pause_24 else R.drawable.ic_baseline_play_arrow_24
            ),
            contentDescription = stringResource(
                if (canPause) R.string.pause else R.string.resume
            )
        )
    }
    IconButton(onClick = { action(UpdatesPageAction.Control(item, BookAction.Stop)) }) {
        Icon(
            painter = painterResource(R.drawable.ic_baseline_stop_24),
            contentDescription = stringResource(R.string.stop)
        )
    }
}
