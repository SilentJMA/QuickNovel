package com.lagradost.quicknovel.providers

import com.lagradost.quicknovel.R

object GraycityProvider : ReadfromnetAPI() {
    override val name: String = "Graycity"
    override val iconId = R.drawable.icon_efremnet
    override val mainUrl = "https://graycity.net"
    override val iconBackgroundId = R.color.wuxiaWorldOnlineColor
}
