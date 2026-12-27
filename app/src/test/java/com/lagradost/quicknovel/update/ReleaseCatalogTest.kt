package com.lagradost.quicknovel.update

import com.lagradost.cloudstream4.viewmodels.GithubFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseCatalogTest {

    @Test
    fun listWithoutTheRunningTag_dropsTheEntryWhoseTagMatches() {
        val fleet = listOf(release("v3.9.2-fork.3"), release("v3.9.2-fork.2"), release("v3.9.2-fork.1"))

        val tags = releaseChoices(fleet, updateTag = "v3.9.2-fork.2", versionName = "3.9.2").map { it.file.tagName }

        assertEquals(listOf("v3.9.2-fork.3", "v3.9.2-fork.1"), tags)
    }

    @Test
    fun untaggedBuild_dropsTheEntryWhoseDisplayNameMatchesTheVersionName() {
        val fleet = listOf(release("v3.9.3-241226220441"), release("v3.9.2", displayName = "3.9.2"))

        val tags = releaseChoices(fleet, updateTag = "", versionName = "3.9.2").map { it.file.tagName }

        assertEquals(listOf("v3.9.3-241226220441"), tags)
    }

    @Test
    fun repositoryOrder_isPreservedNewestFirst() {
        val fleet = listOf("4.0.0", "3.9.3", "3.9.2").map { release("v$it-241226220441") }

        val tags = releaseChoices(fleet, updateTag = "", versionName = "3.9.2").map { it.file.tagName }

        assertEquals(
            listOf("v4.0.0-241226220441", "v3.9.3-241226220441", "v3.9.2-241226220441"),
            tags,
        )
    }

    @Test
    fun entriesAboveTheCurrentBuild_areNewerAndEntriesBelow_areOlder() {
        val fleet = listOf(
            release("v3.9.3-241226220441"),
            release("v3.9.2-241227000000"),
            release("v3.9.2-241226220441"),
            release("v3.9.1-241225000000"),
        )

        val relations = releaseChoices(fleet, updateTag = "v3.9.2-241226220441", versionName = "3.9.2")
            .map { it.relation }

        assertEquals(
            listOf(ReleaseRelation.NEWER, ReleaseRelation.NEWER, ReleaseRelation.OLDER),
            relations,
        )
    }

    @Test
    fun absentCurrentTag_leavesEveryEntryUnknown() {
        val fleet = listOf(release("v3.9.2-fork.1"), release("v3.9.1-241225000000"))

        val relations = releaseChoices(
            fleet,
            updateTag = "v3.9.2-fork.9",
            versionName = "3.9.2",
        ).map { it.relation }

        assertEquals(listOf(ReleaseRelation.UNKNOWN, ReleaseRelation.UNKNOWN), relations)
    }

    @Test
    fun stampedTag_labelCarriesTheStamp() {
        val fleet = listOf(release("v3.9.2-241226220441"))

        val label = releaseChoices(fleet, updateTag = "", versionName = "3.9.2").single().label

        assertEquals("3.9.2 (241226220441)", label)
    }

    @Test
    fun namedTag_labelCarriesTheSuffix() {
        val fleet = listOf(release("v3.9.2-fork.2"))

        val label = releaseChoices(fleet, updateTag = "", versionName = "3.9.2").single().label

        assertEquals("3.9.2 (fork.2)", label)
    }

    @Test
    fun tagWithoutASuffix_labelIsTheVersionName() {
        val fleet = listOf(release("v3.9.2"))

        val label = releaseChoices(fleet, updateTag = "", versionName = "3.9.2").single().label

        assertEquals("3.9.2", label)
    }

    @Test
    fun releaseNotes_declareTheVersionCodeLine() {
        assertEquals(66, declaredVersionCode(body(versionCode = 66)))
    }

    @Test
    fun releaseNotesWithoutTheLine_declareNoVersionCode() {
        val prose = "QuickNovel 3.9.2-fork.2\n\nBug fixes and translation updates."

        assertNull(declaredVersionCode(prose))
    }

    @Test
    fun malformedVersionCode_isIgnoredRatherThanThrown() {
        assertNull(declaredVersionCode(notes("versionCode abc")))
    }

    @Test
    fun emptyReleaseNotes_declareNoVersionCode() {
        assertNull(declaredVersionCode(""))
    }

    @Test
    fun versionCodeInProse_declaresNoVersionCode() {
        assertNull(declaredVersionCode("Reverts the versionCode 65 from the last attempt."))
    }

    @Test
    fun advisoryVersionCode_neverChangesTheRelation() {
        val fleet = listOf(
            release("v3.9.2-241227000000", changeLog = body(versionCode = 999)),
            release("v3.9.2-241226220441", changeLog = ""),
            release("v3.9.1-241225000000", changeLog = body(versionCode = 65)),
        )

        val relations = releaseChoices(fleet, updateTag = "v3.9.2-241226220441", versionName = "3.9.2")
            .map { it.relation to it.declaredVersionCode }

        assertEquals(
            listOf(
                ReleaseRelation.NEWER to 999,
                ReleaseRelation.OLDER to 65,
            ),
            relations,
        )
    }

    private fun notes(line: String) = """
        ## What changed

        One fix, then the build metadata line:

        $line
    """.trimIndent()

    private fun body(versionCode: Int) =
        "Fork build of QuickNovel 3.9.2 (versionCode $versionCode).\n\n" +
            "- Commit: `e23a83f`\n" +
            "- Build stamp: `271226012420` (UTC, `DDMMYYHHMMSS`)"

    private fun release(
        tagName: String,
        displayName: String = "QuickNovel-$tagName",
        changeLog: String = "",
    ) = GithubFile(
        digest = "sha256:885c9f123492d1e3d3319f1b214edd579a03dcda0b43b8806d3a25c5b5313067",
        downloadUrl = "https://github.com/SilentJMA/QuickNovel/releases/download/$tagName/$displayName.apk",
        displayName = displayName,
        changeLog = changeLog,
        tagName = tagName,
        nodeId = "RE_kwDOtest",
    )
}
