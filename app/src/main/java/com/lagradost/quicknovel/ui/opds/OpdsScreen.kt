package com.lagradost.quicknovel.ui.opds

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.lagradost.cloudstream4.compose.rounded
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.opds.OpdsEntry
import com.mihon.material.AppBar
import com.mihon.material.Scaffold
import com.mihon.material.padding
import kotlinx.collections.immutable.PersistentList

@Composable
fun OpdsScreen(
    state: OpdsState,
    action: (OpdsAction) -> Unit,
    onNavigateUp: () -> Unit,
) {
    BackHandler(state.canGoUp) {
        action(OpdsAction.Up)
    }

    BackHandler(state.searchOpen) {
        action(OpdsAction.CloseSearch)
    }

    state.choices?.let { choices ->
        OpdsChoiceSheet(choices, action)
    }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = state.catalogName,
                subtitle = state.section?.takeUnless { it == state.catalogName },
                navigateUp = {
                    if (state.canGoUp) action(OpdsAction.Up) else onNavigateUp()
                },
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = { action(OpdsAction.OpenSearch) }) {
                        Icon(
                            painter = painterResource(R.drawable.search_icon),
                            contentDescription = stringResource(R.string.opds_search_catalog)
                        )
                    }
                    IconButton(onClick = { action(OpdsAction.Refresh) }) {
                        Icon(
                            painter = painterResource(R.drawable.refresh),
                            contentDescription = stringResource(R.string.opds_refresh)
                        )
                    }
                },
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.searchOpen) {
                OpdsSearchField(
                    query = state.query,
                    onQueryChange = { query -> action(OpdsAction.SetQuery(query)) },
                    onSubmit = { action(OpdsAction.SubmitSearch) },
                    onClose = { action(OpdsAction.CloseSearch) },
                )
            }

            OpdsContent(
                state = state,
                action = action,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Composable
private fun OpdsContent(
    state: OpdsState,
    action: (OpdsAction) -> Unit,
    modifier: Modifier,
) {
    when {
        state.error != null && state.entries.isEmpty() -> OpdsMessage(
            text = state.error.toString(),
            modifier = modifier,
            action = action,
        )

        state.loading && state.entries.isEmpty() -> Box(
            contentAlignment = Alignment.Center,
            modifier = modifier,
        ) {
            CircularProgressIndicator()
        }

        state.entries.isEmpty() -> OpdsMessage(
            text = stringResource(R.string.no_data),
            modifier = modifier,
            action = null,
        )

        else -> LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(
                start = 10.dp,
                end = 10.dp,
                top = 10.dp,
                bottom = 80.dp
            ),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items(state.entries, key = { entry -> entry.id }) { entry ->
                OpdsRow(entry) {
                    action(OpdsAction.Open(entry))
                }
            }

            if (state.hasMore || state.loadingMore) {
                item(key = "more") {
                    LoadMoreRow(state.loadingMore) {
                        action(OpdsAction.LoadMore)
                    }
                }
            }
        }
    }
}

@Composable
private fun OpdsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.opds_search_catalog)) },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.search_icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.close_24px),
                    contentDescription = stringResource(R.string.cancel),
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .focusRequester(focusRequester),
    )
}

@Composable
private fun OpdsMessage(
    text: String,
    modifier: Modifier,
    action: ((OpdsAction) -> Unit)?,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.padding(20.dp),
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Button(onClick = { action(OpdsAction.Refresh) }) {
                Text(stringResource(R.string.opds_retry))
            }
        }
    }
}

@Composable
private fun LoadMoreRow(loading: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        } else {
            Button(onClick = onClick) {
                Text(stringResource(R.string.opds_load_more))
            }
        }
    }
}

@Composable
private fun OpdsRow(entry: OpdsEntry, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .rounded()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
    ) {
        OpdsCover(
            url = entry.coverUrl,
            isSection = !entry.isDownloadable,
            modifier = Modifier
                .padding(start = 8.dp)
                .width(56.dp)
                .height(72.dp)
                .rounded(),
        )
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = MaterialTheme.padding.medium)
        ) {
            Text(
                text = entry.title,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = entry.author
                ?: entry.summary
                ?: if (!entry.isDownloadable) stringResource(R.string.opds_section) else null
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            painter = painterResource(
                if (entry.isDownloadable) R.drawable.netflix_download else R.drawable.ic_baseline_arrow_forward_24
            ),
            contentDescription = if (entry.isDownloadable) {
                stringResource(R.string.download)
            } else {
                stringResource(R.string.opds_section)
            },
            modifier = Modifier
                .padding(end = MaterialTheme.padding.medium)
                .size(24.dp),
        )
    }
}

@Composable
private fun OpdsCover(url: String?, isSection: Boolean, modifier: Modifier) {
    val fallback = painterResource(
        if (isSection) R.drawable.folder_24px else R.drawable.book_2_24px
    )
    val placeholder: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Icon(
                painter = fallback,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
        }
    }

    if (url == null) {
        placeholder()
        return
    }

    if (url.startsWith("data:")) {
        val bitmap = remember(url) { decodeDataUri(url) }
        if (bitmap == null) {
            placeholder()
        } else {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier,
            )
        }
        return
    }

    val context = LocalContext.current
    val request = remember(context, url) {
        ImageRequest.Builder(context).data(url).crossfade(true).build()
    }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpdsChoiceSheet(
    choices: PersistentList<OpdsChoice>,
    action: (OpdsAction) -> Unit,
) {    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        onDismissRequest = { action(OpdsAction.DismissChoices) },
        dragHandle = {},
        shape = RectangleShape,
    ) {
        Text(
            text = stringResource(R.string.opds_choose_file),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(MaterialTheme.padding.medium),
        )
        LazyColumn(
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(choices, key = { choice -> "${choice.entry.id}/${choice.url}" }) { choice ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { action(OpdsAction.Download(choice)) }
                        .padding(horizontal = MaterialTheme.padding.medium, vertical = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.netflix_download),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.padding(start = MaterialTheme.padding.medium)) {
                        Text(
                            text = choice.title,
                            color = MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = choice.label ?: stringResource(R.string.opds_epub),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Some catalogs ship their thumbnails inline instead of as a URL. */
private fun decodeDataUri(url: String): Bitmap? {
    return try {
        val separator = url.indexOf(',')
        if (separator < 0) return null
        val bytes = Base64.decode(url.substring(separator + 1), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (t: Throwable) {
        null
    }
}
