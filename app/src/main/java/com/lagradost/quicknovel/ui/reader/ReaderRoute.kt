package com.lagradost.quicknovel.ui.reader

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ReadActivityViewModel
import com.lagradost.quicknovel.SpanDisplay
import com.lagradost.quicknovel.TTSHelper
import com.lagradost.quicknovel.mvvm.Resource
import com.lagradost.quicknovel.search.SearchOutcome
import com.lagradost.quicknovel.ui.ScrollVisibilityIndex
import com.lagradost.quicknovel.util.divCeil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val SEARCH_DEBOUNCE_MS = 250L

@Composable
internal fun ReaderRoute(
    viewModel: ReadActivityViewModel,
    batteryPercent: Int?,
    pageTurns: Flow<Int>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val localDensity = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val chapter by viewModel.chapter.observeState()
    val loading by viewModel.loadingStatus.observeState()
    val bottomVisible by viewModel.bottomVisibility.observeState()
    val title by viewModel.title.observeState()
    val chapterTile by viewModel.chapterTile.observeState()
    val ttsLine by viewModel.ttsLine.observeState()
    val ttsWord by viewModel.ttsWord.observeState()
    val ttsStatus by viewModel.ttsStatus.observeState()
    val ttsRemaining by viewModel.ttsTimeRemaining.observeState()
    val searchOutcome by viewModel.searchOutcome.observeState()
    val readingModeLive by viewModel.readingModeLive.observeState()

    val textColor by viewModel.textColorLive.observeState()
    val backgroundColor by viewModel.backgroundColorLive.observeState()
    val textSize by viewModel.textSizeLive.observeState()
    val textFont by viewModel.textFontLive.observeState()
    val bionicReading by viewModel.bionicReadingLive.observeState()
    val textVerticalPadding by viewModel.textVerticalPaddingLive.observeState()
    val paddingHorizontal by viewModel.paddingHorizontalLive.observeState()
    val paddingVertical by viewModel.paddingVerticalLive.observeState()
    val showClock by viewModel.showTimeLive.observeState()
    val showBattery by viewModel.showBatteryLive.observeState()
    val showDivider by viewModel.showDividerLive.observeState()

    val font = textFont ?: viewModel.textFont
    val style = remember(
        font,
        textColor,
        backgroundColor,
        textSize,
        bionicReading,
        textVerticalPadding,
        paddingHorizontal,
        paddingVertical,
    ) {
        val sizeSp = (textSize ?: viewModel.textSize).toFloat()
        ReaderStyle(
            typeface = readerTypeface(font),
            textSizePx = with(localDensity) { sizeSp.sp.toPx() },
            textColor = textColor ?: viewModel.textColor,
            backgroundColor = backgroundColor ?: viewModel.backgroundColor,
            bionicReading = bionicReading ?: viewModel.bionicReading,
            horizontalPaddingPx = ((paddingHorizontal ?: viewModel.paddingHorizontal) * localDensity.density).toInt(),
            verticalPaddingPx = ((paddingVertical ?: viewModel.paddingVertical) * localDensity.density).toInt(),
            lineSpacingPx = (textVerticalPadding ?: viewModel.textVerticalPadding) * localDensity.density,
        )
    }

    val chrome = remember { ReaderChrome() }
    var place by remember { mutableStateOf(ReaderPlace()) }
    var pageIndex by remember { mutableStateOf(1) }
    var pageCount by remember { mutableStateOf(0) }
    var searchVisible by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var previewImage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(chapter) {
        if (chapter?.seekToDesired == true) {
            place = place.requested(viewModel.desiredIndex)
        }
    }

    LaunchedEffect(query, searchVisible) {
        if (!searchVisible) return@LaunchedEffect
        delay(SEARCH_DEBOUNCE_MS)
        viewModel.startSearch(query)
    }

    val search = searchOutcome.toMarks()
    val runningTts = ttsStatus != null && ttsStatus != TTSHelper.TTSStatus.IsStopped

    val actions = ReaderActions(
        onBack = onBack,
        onToggleChrome = { viewModel.switchVisibility() },
        onSettings = { chrome.show(ReaderPanel.Settings) },
        onChapters = { chrome.show(ReaderPanel.Chapters) },
        onRotate = { chrome.show(ReaderPanel.Rotation) },
        onSearchOpen = { searchVisible = true },
        onSearchClose = {
            searchVisible = false
            query = ""
            viewModel.cancelSearch()
        },
        onSearchQuery = { query = it },
        onSearchStep = { delta ->
            val outcome = searchOutcome ?: return@ReaderActions
            if (outcome.hits.isEmpty()) return@ReaderActions
            val current = outcome.activeHit.takeIf { it in outcome.hits.indices } ?: 0
            val target = (current + delta + outcome.hits.size) % outcome.hits.size
            viewModel.selectHit(target)
        },
        onTtsPlay = { viewModel.startTTS() },
        onTtsPausePlay = { viewModel.pausePlayTTS() },
        onTtsStop = { viewModel.stopTTS() },
        onTtsForward = { viewModel.forwardsTTS() },
        onTtsBackward = { viewModel.backwardsTTS() },
        onNotice = { notice -> handleNotice(viewModel, notice) },
        onEndReached = { viewModel.extendReadArea() },
        onImageTap = { source -> previewImage = source },
        onSeekApplied = { place = place.applied() },
        onPosition = { page, index, count ->
            pageIndex = index + 1
            pageCount = count
            if (!page.isNotice && !place.isStaleReport(page.chapter)) {
                place = place.reported(page.scrollIndex())
                val first = page.firstLine()
                viewModel.onScroll(
                    ScrollVisibilityIndex(
                        firstInMemory = first,
                        lastInMemory = page.lastLine(),
                        firstFullyVisible = first,
                        lastHalfVisible = null,
                        firstFullyVisibleUnderLine = first,
                    )
                )
            }
        },
    )

    BoxWithConstraints(modifier.fillMaxSize()) {
        val cutout = WindowInsets.displayCutout
        val insets = ReaderInsets(
            left = cutout.getLeft(localDensity, layoutDirection),
            top = cutout.getTop(localDensity),
            right = cutout.getRight(localDensity, layoutDirection),
            bottom = cutout.getBottom(localDensity),
        )
        val viewport = readerViewport(
            widthPx = constraints.maxWidth,
            heightPx = constraints.maxHeight,
            horizontalPaddingPx = style.horizontalPaddingPx,
            verticalPaddingPx = style.verticalPaddingPx,
            insets = insets,
        )
        val items: List<SpanDisplay> = chapter?.data?.toList().orEmpty()
        val document = rememberDocument(items, style, viewport.widthPx, viewport.heightPx)

        val loaded = loading
        val status = when {
            loaded is Resource.Failure -> ReaderStatus.Failed(loaded.errorString)
            !document.isEmpty -> ReaderStatus.Ready(document)
            loaded is Resource.Loading -> ReaderStatus.Loading(loaded.url)
            loaded == null -> ReaderStatus.Loading(null)
            else -> ReaderStatus.Empty
        }

        ReaderScreen(
            ui = ReaderUi(
                status = status,
                style = style,
                speech = ttsLine?.let { line ->
                    ReaderSpeech(
                        chapter = line.index,
                        sentence = line.startChar until line.endChar,
                        word = ttsWord,
                    )
                },
                search = search,
                place = place,
                chromeVisible = bottomVisible != false,
                bookTitle = title.orEmpty(),
                chapterTitle = chapterTile?.asString(context).orEmpty(),
                pageIndex = pageIndex,
                pageCount = pageCount,
                showClock = showClock ?: viewModel.showTime,
                showBattery = showBattery ?: viewModel.showBattery,
                showDivider = showDivider ?: viewModel.showDivider,
                batteryPercent = batteryPercent,
                tts = ReaderTts(
                    running = runningTts,
                    paused = ttsStatus == TTSHelper.TTSStatus.IsPaused,
                    stopIn = ttsRemaining?.let { minutes ->
                        stringResource(R.string.sleep_format_stop, minutes.divCeil(60_000L))
                    },
                ),
                searchVisible = searchVisible,
                searchQuery = query,
                searchPosition = (searchOutcome?.activeHit ?: -1) + 1,
                searchTotal = searchOutcome?.hits?.size ?: 0,
                lockScroll = runningTts && viewModel.ttsLock,
                pageTurns = pageTurns,
                readingMode = ReaderReadingMode.fromPref(readingModeLive ?: viewModel.readingMode.prefValue),
            ),
            actions = actions,
            insets = insets,
        )

        previewImage?.let { source ->
            ReaderImagePreview(
                source = source,
                load = { image -> viewModel.book.loadImageBitmap(image) },
                onDismiss = { previewImage = null },
            )
        }
    }

    val bookLoaded by viewModel.bookLoaded.observeState()
    if (bookLoaded == true) {
        ReaderChromeHost(chrome = chrome, viewModel = viewModel)
    }
}

private fun handleNotice(viewModel: ReadActivityViewModel, notice: ReaderNotice) {
    when (notice) {
        is ReaderNotice.Failed -> viewModel.reloadChapter(notice.chapter)
        is ReaderNotice.ChapterLink -> viewModel.seekToChapter(notice.chapter)
        is ReaderNotice.Loading -> Unit
    }
}

@Composable
private fun SearchOutcome?.toMarks(): List<ReaderSearchMark> = remember(this) {
    this?.let { outcome ->
        outcome.hits.mapIndexed { index, hit ->
            ReaderSearchMark(
                chapter = hit.chapterIndex,
                start = hit.charStart,
                end = hit.charEnd,
                active = index == outcome.activeHit,
            )
        }
    }.orEmpty()
}

@Composable
private fun rememberDocument(
    items: List<SpanDisplay>,
    style: ReaderStyle,
    widthPx: Int,
    heightPx: Int,
): ReaderDocument {
    val context = LocalContext.current
    val document: MutableState<ReaderDocument> = remember { mutableStateOf(ReaderDocument.Empty) }
    LaunchedEffect(items, style, widthPx, heightPx) {
        if (items.isEmpty() || widthPx <= 0 || heightPx <= 0) {
            document.value = ReaderDocument.Empty
            return@LaunchedEffect
        }
        document.value = withContext(Dispatchers.Default) {
            ReaderPaginator.paginate(items, style, widthPx, heightPx, context)
        }
    }
    return document.value
}

@Composable
internal fun <T> LiveData<T>.observeState(): State<T?> {
    val owner: LifecycleOwner = LocalLifecycleOwner.current
    val state = remember(this) { mutableStateOf(value) }
    DisposableEffect(this, owner) {
        val observer = Observer<T> { state.value = it }
        observe(owner, observer)
        onDispose { removeObserver(observer) }
    }
    return state
}
