package com.lagradost.quicknovel.update

import com.lagradost.cloudstream4.viewmodels.GithubFile

/**
 * True when [release] is the build that is already installed.
 *
 * Fork releases are tagged per build (v3.9.2-fork.2, v3.9.2-fork.3, ...) while the version
 * name stays the upstream one, so the tag is what identifies a build. [updateTag] is the tag
 * the running APK was built from, baked in at build time. Builds that were not made by the
 * release workflow carry no tag and fall back to the asset name upstream releases use.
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
