package com.lagradost.quicknovel.ui.export

import com.lagradost.quicknovel.epub.export.EpubExportResult

sealed interface EpubExportState {
    data object Idle : EpubExportState

    data object Working : EpubExportState

    data class Reported(val result: EpubExportResult) : EpubExportState
}
