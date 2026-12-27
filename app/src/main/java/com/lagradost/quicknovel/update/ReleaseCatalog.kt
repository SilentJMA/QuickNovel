package com.lagradost.quicknovel.update

import com.lagradost.cloudstream4.viewmodels.GithubFile

enum class ReleaseRelation { NEWER, OLDER, UNKNOWN }

data class ReleaseChoice(
    val file: GithubFile,
    val label: String,
    val relation: ReleaseRelation,
    val declaredVersionCode: Int?,
)

private val VERSION_CODE_LINE = Regex("""\(versionCode\s+(\d+)\)""")

fun declaredVersionCode(changeLog: String): Int? =
    VERSION_CODE_LINE.find(changeLog)?.groupValues?.get(1)?.toIntOrNull()

fun releaseChoices(
    releases: List<GithubFile>,
    updateTag: String,
    versionName: String,
): List<ReleaseChoice> {
    val currentIndex = releases.indexOfFirst { isCurrentRelease(it, updateTag, versionName) }

    return releases.withIndex()
        .filterNot { (_, release) -> isCurrentRelease(release, updateTag, versionName) }
        .map { (index, release) ->
            ReleaseChoice(
                file = release,
                label = buildLabel(release.tagName, versionName),
                relation = when {
                    currentIndex < 0 -> ReleaseRelation.UNKNOWN
                    index < currentIndex -> ReleaseRelation.NEWER
                    else -> ReleaseRelation.OLDER
                },
                declaredVersionCode = declaredVersionCode(release.changeLog),
            )
        }
}
