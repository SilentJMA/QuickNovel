package com.lagradost.quicknovel.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.quicknovel.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.text.DateFormat
import java.util.Date

internal sealed interface ReaderStatus {
    data class Loading(val message: String?) : ReaderStatus
    data class Failed(val message: String) : ReaderStatus
    data object Empty : ReaderStatus
    data class Ready(val document: ReaderDocument) : ReaderStatus
}

internal data class ReaderTts(
    val running: Boolean,
    val paused: Boolean,
    val stopIn: String?,
)

internal data class ReaderUi(
    val status: ReaderStatus,
    val style: ReaderStyle,
    val speech: ReaderSpeech?,
    val search: List<ReaderSearchMark>,
    val place: ReaderPlace,
    val chromeVisible: Boolean,
    val bookTitle: String,
    val chapterTitle: String,
    val pageIndex: Int,
    val pageCount: Int,
    val showClock: Boolean,
    val showBattery: Boolean,
    val showDivider: Boolean,
    val batteryPercent: Int?,
    val tts: ReaderTts?,
    val searchVisible: Boolean,
    val searchQuery: String,
    val searchPosition: Int,
    val searchTotal: Int,
    val lockScroll: Boolean,
    val pageTurns: Flow<Int>,
    val readingMode: ReaderReadingMode,
)

internal data class ReaderActions(
    val onBack: () -> Unit,
    val onToggleChrome: () -> Unit,
    val onSettings: () -> Unit,
    val onChapters: () -> Unit,
    val onRotate: () -> Unit,
    val onSearchOpen: () -> Unit,
    val onSearchClose: () -> Unit,
    val onSearchQuery: (String) -> Unit,
    val onSearchStep: (Int) -> Unit,
    val onTtsPlay: () -> Unit,
    val onTtsPausePlay: () -> Unit,
    val onTtsStop: () -> Unit,
    val onTtsForward: () -> Unit,
    val onTtsBackward: () -> Unit,
    val onNotice: (ReaderNotice) -> Unit,
    val onPosition: (page: ReaderPage, index: Int, count: Int) -> Unit,
    val onEndReached: () -> Unit,
    val onSeekApplied: () -> Unit,
    val onImageTap: (String) -> Unit,
)

@Composable
internal fun ReaderScreen(
    ui: ReaderUi,
    actions: ReaderActions,
    insets: ReaderInsets,
    modifier: Modifier = Modifier,
) {
    val style = ui.style
    Box(
        modifier
            .fillMaxSize()
            .background(Color(style.backgroundColor))
            .semantics { testTagsAsResourceId = true }
    ) {
        when (val status = ui.status) {
            is ReaderStatus.Ready -> if (ui.readingMode == ReaderReadingMode.SCROLL) {
                ReaderScroll(
                    document = status.document,
                    style = style,
                    speech = ui.speech,
                    search = ui.search,
                    place = ui.place,
                    lockScroll = ui.lockScroll,
                    onPosition = actions.onPosition,
                    onEndReached = actions.onEndReached,
                    onSeekApplied = actions.onSeekApplied,
                    onTapText = actions.onToggleChrome,
                    onNotice = actions.onNotice,
                    onImageTap = actions.onImageTap,
                    pageTurns = ui.pageTurns,
                    insets = insets,
                )
            } else {
                ReaderPager(
                    document = status.document,
                    style = style,
                    speech = ui.speech,
                    search = ui.search,
                    place = ui.place,
                    lockScroll = ui.lockScroll,
                    onPosition = actions.onPosition,
                    onEndReached = actions.onEndReached,
                    onSeekApplied = actions.onSeekApplied,
                    onTapText = actions.onToggleChrome,
                    onNotice = actions.onNotice,
                    onImageTap = actions.onImageTap,
                    pageTurns = ui.pageTurns,
                    insets = insets,
                )
            }

            is ReaderStatus.Failed -> ReaderMessage(status.message, style, loading = false)
            is ReaderStatus.Loading -> ReaderMessage(status.message, style, loading = true)
            ReaderStatus.Empty -> ReaderMessage(
                stringResource(R.string.no_chapters_found),
                style,
                loading = false,
            )
        }

        if (ui.status is ReaderStatus.Ready && !ui.chromeVisible && (ui.showClock || ui.showBattery)) {
            ReaderStatusLine(
                ui = ui,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
            )
        }

        AnimatedVisibility(
            visible = ui.chromeVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it },
        ) {
            ReaderToolbar(ui, actions)
        }

        AnimatedVisibility(
            visible = ui.chromeVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                    .navigationBarsPadding()
            ) {
                if (ui.showClock || ui.showBattery) {
                    ReaderStatusLine(ui = ui)
                }
                if (ui.searchVisible) {
                    ReaderSearchBar(ui, actions)
                }
                if (ui.tts?.running == true) {
                    ReaderTtsControls(ui, actions)
                } else {
                    ReaderActionBar(ui, actions)
                }
            }
        }
    }
}

@Composable
private fun ReaderMessage(message: String?, style: ReaderStyle, loading: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color(style.textColor))
        }
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(text = message, color = Color(style.textColor))
        }
    }
}

@Composable
private fun ReaderStatusLine(ui: ReaderUi, modifier: Modifier = Modifier) {
    val time by rememberClock(ui.showClock)
    val battery = ui.batteryPercent
    val color = Color(ui.style.textColor).copy(alpha = 0.7f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (ui.showClock) time else "",
            color = color,
            style = MaterialTheme.typography.labelSmall,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = if (ui.showBattery) {
                stringResource(R.string.battery_format, battery ?: 0)
            } else {
                ""
            },
            color = color,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

private const val CLOCK_TICK_MS = 20_000L

@Composable
private fun rememberClock(enabled: Boolean): State<String> = produceState("", enabled) {
    if (!enabled) return@produceState
    val format = DateFormat.getTimeInstance(DateFormat.SHORT)
    while (true) {
        value = format.format(Date())
        delay(CLOCK_TICK_MS)
    }
}

@Composable
private fun ReaderToolbar(ui: ReaderUi, actions: ReaderActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .statusBarsPadding()
            .height(56.dp)
            .testTag(ReaderTags.TOOLBAR),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onBack) {
            ReaderIcon(R.drawable.ic_baseline_arrow_back_24, R.string.close)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = ui.bookTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = ui.chapterTitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ReaderAction(R.drawable.ic_search, R.string.search_reader_action, actions.onSearchOpen)
    }
}

@Composable
private fun ReaderAction(icon: Int, description: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        ReaderIcon(icon, description)
    }
}

@Composable
private fun ReaderIcon(icon: Int, description: Int) {
    Icon(
        painter = painterResource(icon),
        contentDescription = stringResource(description),
        tint = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ReaderActionBar(ui: ReaderUi, actions: ReaderActions) {
    Column(Modifier.fillMaxWidth()) {
        if (ui.showDivider) {
            LinearProgressIndicator(
                progress = { progressOf(ui.pageIndex, ui.pageCount) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .testTag(ReaderTags.DIVIDER),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.search_reader_counter, ui.pageIndex, ui.pageCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(start = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            ReaderAction(R.drawable.ic_baseline_screen_rotation_24, R.string.read_action_screen_rotation, actions.onRotate)
            ReaderAction(R.drawable.ic_baseline_play_arrow_24, R.string.read_action_tts, actions.onTtsPlay)
            ReaderAction(R.drawable.ic_baseline_list_24, R.string.read_action_chapters, actions.onChapters)
            ReaderAction(R.drawable.ic_outline_settings_24, R.string.read_action_settings, actions.onSettings)
        }
    }
}

@Composable
private fun ReaderTtsControls(ui: ReaderUi, actions: ReaderActions) {
    Column(Modifier.fillMaxWidth()) {
        ui.tts?.stopIn?.let { stopIn ->
            Text(
                text = stopIn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ReaderAction(R.drawable.ic_baseline_fast_rewind_24, R.string.read_action_tts, actions.onTtsBackward)
            ReaderAction(R.drawable.ic_baseline_stop_24, R.string.read_action_tts, actions.onTtsStop)
            ReaderAction(
                icon = if (ui.tts?.paused == true) {
                    R.drawable.ic_baseline_play_arrow_24
                } else {
                    R.drawable.ic_baseline_pause_24
                },
                description = R.string.read_action_tts,
                onClick = actions.onTtsPausePlay,
            )
            ReaderAction(R.drawable.ic_baseline_fast_forward_24, R.string.read_action_tts, actions.onTtsForward)
        }
    }
}

@Composable
private fun ReaderSearchBar(ui: ReaderUi, actions: ReaderActions) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = ui.searchQuery,
            onValueChange = actions.onSearchQuery,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_reader_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { actions.onSearchStep(1) }),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.search_reader_counter, ui.searchPosition, ui.searchTotal),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        ReaderAction(R.drawable.ic_baseline_fast_rewind_24, R.string.search_reader_previous) { actions.onSearchStep(-1) }
        ReaderAction(R.drawable.ic_baseline_fast_forward_24, R.string.search_reader_next) { actions.onSearchStep(1) }
        ReaderAction(R.drawable.ic_baseline_stop_24, R.string.search_reader_close, actions.onSearchClose)
    }
}

internal fun progressOf(index: Int, count: Int): Float =
    if (count <= 0) 0f else (index.toFloat() / count.toFloat()).coerceIn(0f, 1f)
