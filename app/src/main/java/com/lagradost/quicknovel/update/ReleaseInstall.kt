package com.lagradost.quicknovel.update

enum class InstallRoute { INSTALL, MANUAL_INSTALL }

fun installRoute(installedVersionCode: Long, candidateVersionCode: Long?): InstallRoute =
    when {
        candidateVersionCode == null -> InstallRoute.INSTALL
        candidateVersionCode >= installedVersionCode -> InstallRoute.INSTALL
        else -> InstallRoute.MANUAL_INSTALL
    }
