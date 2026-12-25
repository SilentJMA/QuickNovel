package com.lagradost.quicknovel.update

import com.lagradost.cloudstream4.viewmodels.GithubFile

/**
 * True when [release] is the build that is already installed.
 *
 * Fork releases are tagged per build (v3.9.2-241226220441) while the version name stays the
 * upstream one (3.9.2), so the tag is what identifies a build. [updateTag] is the tag the running
 * APK was built from, baked in at build time. A build that carries no tag was not made by the
 * release workflow: it falls back to the asset name upstream releases use, which no fork asset
 * matches, so such a build is always offered the latest release.
 */
fun isCurrentRelease(
    release: GithubFile,
    updateTag: String,
    versionName: String,
): Boolean = if (updateTag.isNotEmpty()) {
    release.tagName == updateTag
} else {
    release.displayName == versionName
}

/**
 * The running build, named the way its release is named: [versionName], plus the stamp from
 * [updateTag] when the build has one, as in `3.9.2 (241226220441)`.
 */
fun buildLabel(
    updateTag: String,
    versionName: String,
): String {
    val tag = updateTag.removePrefix("v")
    if (!tag.startsWith("$versionName-")) return versionName

    val stamp = tag.removePrefix("$versionName-")
    return if (stamp.isEmpty()) versionName else "$versionName ($stamp)"
}
