package com.lagradost.quicknovel.update

import com.lagradost.cloudstream4.viewmodels.GithubFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckTest {

    @Test
    fun sameTag_meansTheInstalledBuildIsCurrent() {
        assertTrue(
            isCurrentRelease(
                release = release(tagName = "v3.9.2-fork.2"),
                updateTag = "v3.9.2-fork.2",
                versionName = "3.9.2",
            )
        )
    }

    @Test
    fun laterForkTag_meansAnUpdateIsWaiting() {
        assertFalse(
            isCurrentRelease(
                release = release(tagName = "v3.9.2-fork.3"),
                updateTag = "v3.9.2-fork.2",
                versionName = "3.9.2",
            )
        )
    }

    @Test
    fun sharedVersionName_doesNotHideAForkUpdate() {
        assertFalse(
            isCurrentRelease(
                release = release(tagName = "v3.9.2-fork.3", displayName = "3.9.2"),
                updateTag = "v3.9.2-fork.2",
                versionName = "3.9.2",
            )
        )
    }

    @Test
    fun forkAssetName_neverMatchesOnItsOwn() {
        assertFalse(
            isCurrentRelease(
                release = release(tagName = "v3.9.2-fork.2"),
                updateTag = "",
                versionName = "3.9.2",
            )
        )
    }

    @Test
    fun withoutBakedTag_fallsBackToTheUpstreamAssetName() {
        assertTrue(
            isCurrentRelease(
                release = release(tagName = "v3.9.2", displayName = "3.9.2"),
                updateTag = "",
                versionName = "3.9.2",
            )
        )
    }

    @Test
    fun stampedBuild_isLabelledWithItsStamp() {
        assertEquals("3.9.2 (241226220441)", buildLabel("v3.9.2-241226220441", "3.9.2"))
    }

    @Test
    fun namedTag_isLabelledWithItsSuffix() {
        assertEquals("3.9.2 (fork.2)", buildLabel("v3.9.2-fork.2", "3.9.2"))
    }

    @Test
    fun buildWithoutATag_isLabelledWithTheVersionName() {
        assertEquals("3.9.2", buildLabel("", "3.9.2"))
    }

    @Test
    fun tagWithoutASuffix_isLabelledWithTheVersionName() {
        assertEquals("3.9.2", buildLabel("v3.9.2", "3.9.2"))
    }

    @Test
    fun tagFromAnotherVersion_isIgnored() {
        assertEquals("3.9.3", buildLabel("v3.9.2-fork.2", "3.9.3"))
    }

    private fun release(
        tagName: String,
        displayName: String = "QuickNovel-3.9.2-fork-release",
    ) = GithubFile(
        digest = "sha256:885c9f123492d1e3d3319f1b214edd579a03dcda0b43b8806d3a25c5b5313067",
        downloadUrl = "https://github.com/SilentJMA/QuickNovel/releases/download/$tagName/$displayName.apk",
        displayName = displayName,
        changeLog = "",
        tagName = tagName,
        nodeId = "RE_kwDOtest",
    )
}
