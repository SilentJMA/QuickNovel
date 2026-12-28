package com.lagradost.quicknovel.ui.reader

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lagradost.quicknovel.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the sheet is showing: the picture, the wait for it, or the book's failure to hand it over. */
private sealed interface PreviewImage {
    data object Loading : PreviewImage
    data class Ready(val bitmap: Bitmap) : PreviewImage
    data object Missing : PreviewImage
}

/**
 * One picture of a chapter, full screen on its own, opened by tapping it on the page and closed by
 * tapping anywhere or by Back. The picture is read through [load] again rather than kept from the
 * page, because a page holds a screen-sized copy of it and the sheet wants the whole thing.
 */
@Composable
internal fun ReaderImagePreview(
    source: String,
    load: (String) -> Bitmap?,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val image by produceState<PreviewImage>(initialValue = PreviewImage.Loading, source) {
        value = withContext(Dispatchers.IO) {
            load(source)?.let { PreviewImage.Ready(it) } ?: PreviewImage.Missing
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(R.string.close),
                onClick = onDismiss,
            )
            .testTag(ReaderTags.IMAGE_PREVIEW),
        contentAlignment = Alignment.Center,
    ) {
        when (val shown = image) {
            is PreviewImage.Ready -> Image(
                bitmap = shown.bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(12.dp),
            )

            PreviewImage.Loading -> CircularProgressIndicator(color = Color.White)

            PreviewImage.Missing -> Text(
                text = stringResource(R.string.error_loading),
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier.padding(24.dp),
            )
        }
    }
}
