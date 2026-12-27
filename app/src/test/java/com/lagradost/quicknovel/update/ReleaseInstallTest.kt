package com.lagradost.quicknovel.update

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseInstallTest {

    @Test
    fun unknownCandidateCode_installs() {
        assertEquals(InstallRoute.INSTALL, installRoute(installedVersionCode = 66L, candidateVersionCode = null))
    }

    @Test
    fun candidateEqualToInstalled_installs() {
        assertEquals(InstallRoute.INSTALL, installRoute(installedVersionCode = 65L, candidateVersionCode = 65L))
    }

    @Test
    fun candidateHigherThanInstalled_installs() {
        assertEquals(InstallRoute.INSTALL, installRoute(installedVersionCode = 64L, candidateVersionCode = 65L))
    }

    @Test
    fun candidateOneAboveTheHighestReleaseCode_installs() {
        assertEquals(InstallRoute.INSTALL, installRoute(installedVersionCode = 65L, candidateVersionCode = 66L))
    }

    @Test
    fun candidateLowerThanInstalled_requiresAManualInstall() {
        assertEquals(
            InstallRoute.MANUAL_INSTALL,
            installRoute(installedVersionCode = 66L, candidateVersionCode = 65L),
        )
    }
}
