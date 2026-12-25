package com.lagradost.quicknovel.util

import android.content.Context
import android.content.ContextWrapper
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.compose.BlackButton
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream4.compose.MultiSelectDialog
import com.lagradost.cloudstream4.compose.SingleSelectDialog
import com.lagradost.cloudstream4.compose.SingleSelectionItem
import com.lagradost.cloudstream4.compose.WhiteButton
import com.lagradost.quicknovel.R

object SingleSelectionHelper {
    fun Context.showMultiDialog(
        items: List<String>,
        selectedIndex: List<Int>,
        name: String,
        dismissCallback: () -> Unit,
        callback: (List<Int>) -> Unit,
    ) = showComposed { close ->
        MultiSelectDialog(
            entries = items.asIndexedEntries(),
            selectedKeys = selectedIndex.toSet(),
            title = name,
            confirmText = stringResource(R.string.sort_apply),
            dismissText = stringResource(R.string.sort_cancel),
            dismiss = {
                dismissCallback.invoke()
                close()
            },
            confirm = { selected ->
                callback.invoke(selected.sorted())
                dismissCallback.invoke()
                close()
            },
        )
    }

    fun Context.showDialog(
        items: List<String>,
        selectedIndex: Int,
        name: String,
        showApply: Boolean,
        dismissCallback: () -> Unit,
        callback: (Int) -> Unit,
    ) = showComposed { close ->
        SingleSelectDialog(
            entries = items.asIndexedEntries(),
            selectedKey = selectedIndex,
            title = name,
            confirmText = if (showApply) stringResource(R.string.sort_apply) else null,
            dismissText = if (showApply) stringResource(R.string.sort_cancel) else null,
            dismiss = {
                dismissCallback.invoke()
                close()
            },
            confirm = { selected ->
                callback.invoke(selected)
                dismissCallback.invoke()
                close()
            },
        )
    }

    fun Context.showBottomDialog(
        items: List<String>,
        selectedIndex: Int,
        name: String,
        showApply: Boolean,
        dismissCallback: () -> Unit,
        callback: (Int) -> Unit,
    ) = showComposed { close ->
        SelectionSheet(
            items = items,
            selectedIndex = selectedIndex,
            name = name,
            showApply = showApply,
            onDismiss = {
                dismissCallback.invoke()
                close()
            },
            onSelected = { selected ->
                callback.invoke(selected)
                dismissCallback.invoke()
                close()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionSheet(
    items: List<String>,
    selectedIndex: Int,
    name: String,
    showApply: Boolean,
    onDismiss: () -> Unit,
    onSelected: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val selectedPainter = painterResource(R.drawable.check_24px)
    var selected by remember { mutableStateOf(selectedIndex) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(text = name, modifier = Modifier.padding(vertical = 12.dp))
            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                itemsIndexed(items) { index, item ->
                    SingleSelectionItem(
                        isSelected = index == selected,
                        key = index,
                        text = item,
                        selectedPainter = selectedPainter,
                        onClick = {
                            if (showApply) selected = index else onSelected(index)
                        },
                    )
                }
            }
            if (showApply) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    BlackButton(
                        text = stringResource(R.string.sort_cancel),
                        onClick = onDismiss,
                    )
                    WhiteButton(
                        text = stringResource(R.string.sort_apply),
                        onClick = { onSelected(selected) },
                    )
                }
            }
        }
    }
}

private fun List<String>.asIndexedEntries(): Map<Int, String> =
    withIndex().associate { it.index to it.value }

private fun Context.showComposed(content: @Composable (close: () -> Unit) -> Unit) {
    val activity = findComponentActivity() ?: return
    val host = ComposeView(activity).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
    }
    val close: () -> Unit = { (host.parent as? ViewGroup)?.removeView(host) }
    host.setContent {
        CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides activity) {
            CloudStreamThemeAppSettings {
                content(close)
            }
        }
    }
    activity.addContentView(host, ViewGroup.LayoutParams(0, 0))
}

private fun Context.findComponentActivity(): ComponentActivity? {
    var context: Context? = this
    while (context is ContextWrapper) {
        if (context is ComponentActivity) return context
        context = context.baseContext
    }
    return null
}
