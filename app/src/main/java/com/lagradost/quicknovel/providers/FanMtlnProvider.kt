package com.lagradost.quicknovel.providers

import com.lagradost.quicknovel.R

object FanMtlnProvider : WuxiaBoxAPI() {
    override val name = "FanMTL"
    override val mainUrl = "https://www.fanmtl.com"
    override val isMachineTranslated = true
    override val hasMainPage = true
    override val iconId = R.drawable.icon_fanmtl
}