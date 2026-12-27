package com.lagradost.cloudstream4.viewmodels

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.quicknovel.BuildConfig
import com.lagradost.quicknovel.mvvm.safe
import com.lagradost.quicknovel.update.InstallRoute
import com.lagradost.quicknovel.update.ReleaseChoice
import com.lagradost.quicknovel.update.installRoute
import com.lagradost.quicknovel.update.isCurrentRelease
import com.lagradost.quicknovel.update.releaseChoices
import com.lagradost.cloudstream4.AppSettings
import com.lagradost.cloudstream4.state.ActionHandler
import com.lagradost.cloudstream4.state.DefaultStateContainer
import com.lagradost.cloudstream4.state.SingleActiveQuery
import com.lagradost.cloudstream4.state.StateContainer
import com.lagradost.quicknovel.util.Coroutines.ioSafe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

@Immutable
data class GithubState(
    val dialog: GithubDialog? = null,
)

@Immutable
sealed class GithubUpdateDialogState {
    data class Error(val error: Throwable) : GithubUpdateDialogState()
    data class DownloadProgress(val progress: Long, val total: Long?) : GithubUpdateDialogState()
    object Loading : GithubUpdateDialogState()
    object NoUpdateFound : GithubUpdateDialogState()
    data class UpdateFound(
        val file: GithubFile,
        val newSha: String?,
        val oldSha: String?,
    ) : GithubUpdateDialogState()

    data class ReleasesFound(val choices: List<ReleaseChoice>) : GithubUpdateDialogState()

    data class ManualInstallRequired(
        val choice: ReleaseChoice,
        val candidateVersionCode: Long,
    ) : GithubUpdateDialogState()
}

@Immutable
data class GithubDialog(
    val isPrerelease: Boolean,
    val isFromUser: Boolean,
    val state: GithubUpdateDialogState,
)

/** GitHub file update package */
@Immutable
data class GithubFile(
    /** File digest, sha:xxx */
    val digest: String?,
    /** File url for download */
    val downloadUrl: String,
    /** Filename without the extension */
    val displayName: String,
    /** Changelog, aka the commit message */
    val changeLog: String,
    /** Name of the tag, aka unique release name like vX.X.X or pre-release */
    val tagName: String,
    /** Unique node id */
    val nodeId: String,
)

@Immutable
sealed class GithubAction {
    object AutoSearchForUpdate : GithubAction()
    object SearchForUpdate : GithubAction()
    object Dismiss : GithubAction()
    data class SkipThisUpdate(val file: GithubFile) : GithubAction()
    data class Update(val file: GithubFile) : GithubAction()
    data class SkipUpdate(val file: GithubFile) : GithubAction()
    object ShowOlderReleases : GithubAction()
    data class InstallRelease(val choice: ReleaseChoice) : GithubAction()
    data class SaveReleaseApk(val target: Uri) : GithubAction()
}

interface AppUpdater {
    @Throws
    suspend fun update(
        settings: AppSettings,
        url: String,
        digest: DigestPair?,
        downloadProgress: (Long, Long?) -> Unit,
    )

    @Throws
    suspend fun download(file: GithubFile, onProgress: (Long, Long?) -> Unit): File

    /** The version code the APK declares, or null when it cannot be parsed. */
    fun versionCode(apk: File): Long?

    @Throws
    suspend fun install(settings: AppSettings, file: File)

    @Throws
    suspend fun save(file: File, target: Uri)
}

interface GithubRepository {
    @Throws
    suspend fun getRelease(
        userName: String,
        repository: String,
        prerelease: Boolean,
        prereleaseTag: String,
        contentType: String,
    ): GithubFile

    @Throws
    suspend fun getSha(
        userName: String,
        repository: String,
        tag: String,
    ): String

    @Throws
    suspend fun getReleases(
        userName: String,
        repository: String,
        contentType: String,
    ): List<GithubFile>
}

/** The digest pair to verify that a file is correctly downloaded */
data class DigestPair(
    val algorithm: String,
    val digest: ByteArray,
) {
    companion object {
        // "sha256:XXXX" or "sha256-XXXX" -> "sha256", bytearray(XXXX)
        fun parse(digestPair: String?): DigestPair? {
            if (digestPair == null) return null

            var split = digestPair.split(":", limit = 2)
            if (split.size != 2) {
                split = digestPair.split("-", limit = 2)
            }
            if (split.size != 2) {
                return null
            }

            val digestAlgorithm = split.getOrNull(0) ?: return null
            val digestByteArray = safe { split.getOrNull(1)?.hexToByteArray() } ?: return null

            return DigestPair(digestAlgorithm, digestByteArray)
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        val other = other as? DigestPair ?: return false

        if (algorithm != other.algorithm) return false
        if (!digest.contentEquals(other.digest)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = algorithm.hashCode()
        result = 31 * result + digest.contentHashCode()
        return result
    }
}

/**
 * Cross-platform downloader for updates served by GitHub.
 *
 * To allow this Cross-platform behavior work we split up the UI from the Viewmodel,
 * and the Viewmodel from the installer.
 * ```
 * UI:          Renders the current viewmodel state
 * Viewmodel:   Searches for updates on GitHub
 * AppUpdater:  Installs the update from the raw GitHub url
 *
 * UI -(onAction)-> Viewmodel -(invokes)-> AppUpdater
 *   <---(state)---/        <--(callback)--/
 * ```
 * */
class GithubViewModel(
    val remoteUserName: String,
    val remoteRepository: String,
    val remotePrereleaseTag: String,
    val remoteContentType: String,
    val versionName: String,
    val updateTag: String,
    val isPrerelease: Boolean,
    val isDebug: Boolean,
    val buildSha: String,
    val settings: AppSettings,
    val updater: AppUpdater,
    val repository: GithubRepository,
    val installedVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
) : ViewModel(), StateContainer<GithubState> by DefaultStateContainer(GithubState()),
    ActionHandler<GithubAction> {
    private val updateDispatcher = SingleActiveQuery(Dispatchers.IO)
    private var releaseFile: File? = null

    override fun onAction(action: GithubAction) {
        when (action) {
            GithubAction.SearchForUpdate -> {
                ioSafe {
                    searchForUpdate(prerelease = isPrerelease, fromUser = true)
                }
            }

            GithubAction.Dismiss -> {
                viewModelScope.launch {
                    updateDispatcher.cancel()
                    releaseFile = null
                    updateState { copy(dialog = null) }
                }
            }

            is GithubAction.SkipThisUpdate -> {
                settings.updates.skipUpdate.set(action.file.nodeId)
            }

            GithubAction.AutoSearchForUpdate -> {
                if (!isDebug && settings.updates.showAppUpdates.get()) {
                    ioSafe {
                        searchForUpdate(prerelease = isPrerelease, fromUser = false)
                    }
                }
            }

            is GithubAction.SkipUpdate -> {
                settings.updates.skipUpdate.set(action.file.nodeId)
            }

            is GithubAction.Update -> {
                ioSafe {
                    installUpdate(action.file.downloadUrl, action.file.digest)
                }
            }

            GithubAction.ShowOlderReleases -> {
                ioSafe {
                    publishOlderReleases()
                }
            }

            is GithubAction.InstallRelease -> {
                ioSafe {
                    installRelease(action.choice)
                }
            }

            is GithubAction.SaveReleaseApk -> {
                ioSafe {
                    saveRelease(action.target)
                }
            }
        }
    }

    /** Cancel the old update, and catch possible errors from the block and show as a new state */
    private suspend fun dispatchUpdate(block: /* @Throws */ suspend () -> Unit) {
        updateDispatcher.launch {
            try {
                block()
            } catch (t: Throwable) {
                // If it was canceled ignore it as we probably launched another update check
                if (!isActive) {
                    return@launch
                }
                // Otherwise we display the error
                updateState {
                    copy(dialog = dialog?.copy(state = GithubUpdateDialogState.Error(t)))
                }
            }
        }
    }

    private suspend fun installUpdate(url: String, digestPair: String?) = dispatchUpdate {
        updater.update(
            settings = settings,
            url = url,
            digest = DigestPair.parse(digestPair),
        ) { progress, total ->
            updateState {
                copy(
                    dialog = dialog?.copy(
                        state = GithubUpdateDialogState.DownloadProgress(
                            progress = progress,
                            total = total
                        )
                    )
                )
            }
        }
        updateState {
            copy(
                dialog = null
            )
        }
    }

    private suspend fun publishOlderReleases() = dispatchUpdate {
        val baseDialog = GithubDialog(
            isPrerelease = false,
            isFromUser = true,
            state = GithubUpdateDialogState.Loading,
        )
        updateState { copy(dialog = baseDialog) }

        val releases = repository.getReleases(
            userName = remoteUserName,
            repository = remoteRepository,
            contentType = remoteContentType,
        )
        updateState {
            copy(
                dialog = baseDialog.copy(
                    state = GithubUpdateDialogState.ReleasesFound(
                        choices = releaseChoices(releases, updateTag, versionName),
                    ),
                ),
            )
        }
    }

    private suspend fun installRelease(choice: ReleaseChoice) = dispatchUpdate {
        val baseDialog = GithubDialog(
            isPrerelease = false,
            isFromUser = true,
            state = GithubUpdateDialogState.Loading,
        )
        updateState { copy(dialog = baseDialog) }

        val file = updater.download(choice.file) { progress, total ->
            updateState {
                copy(
                    dialog = dialog?.copy(
                        state = GithubUpdateDialogState.DownloadProgress(progress, total),
                    ),
                )
            }
        }
        releaseFile = file

        val candidate = updater.versionCode(file)
        if (candidate == null || installRoute(installedVersionCode, candidate) == InstallRoute.INSTALL) {
            updater.install(settings, file)
            releaseFile = null
            updateState { copy(dialog = null) }
        } else {
            updateState {
                copy(
                    dialog = baseDialog.copy(
                        state = GithubUpdateDialogState.ManualInstallRequired(choice, candidate),
                    ),
                )
            }
        }
    }

    private suspend fun saveRelease(target: Uri) = dispatchUpdate {
        val file = releaseFile ?: return@dispatchUpdate
        updater.save(file, target)
        releaseFile = null
        updateState { copy(dialog = null) }
    }

    private suspend fun searchForUpdate(
        prerelease: Boolean,
        fromUser: Boolean,
    ) = dispatchUpdate {
        val baseDialog = GithubDialog(
            isPrerelease = prerelease,
            isFromUser = fromUser,
            state = GithubUpdateDialogState.Loading
        )

        updateState {
            copy(dialog = baseDialog)
        }

        // If on pre-release check if the sha matches, as we do not look at the version
        var oldSha: String? = null
        var newSha: String? = null
        if (prerelease) {
            val sha = repository.getSha(
                tag = remotePrereleaseTag,
                userName = remoteUserName,
                repository = remoteRepository,
            )
            oldSha = buildSha.take(7)
            newSha = sha.take(7)

            // Only match the first 7 chars, as that is what is saved
            if (oldSha == newSha) {
                updateState {
                    copy(dialog = baseDialog.copy(state = GithubUpdateDialogState.NoUpdateFound))
                }
                return@dispatchUpdate
            }
        }

        val release = repository.getRelease(
            prerelease = prerelease,
            userName = remoteUserName,
            repository = remoteRepository,
            prereleaseTag = remotePrereleaseTag,
            contentType = remoteContentType
        )

        // If on stable, the latest release has to be the build we are running
        if (!prerelease && isCurrentRelease(release, updateTag, versionName)) {
            updateState {
                copy(dialog = baseDialog.copy(state = GithubUpdateDialogState.NoUpdateFound))
            }
            return@dispatchUpdate
        }

        // If this was automated, and we have pressed "skip this update" then check the node-id
        if (!fromUser && release.nodeId == settings.updates.skipUpdate.get()) {
            updateState {
                copy(dialog = baseDialog.copy(state = GithubUpdateDialogState.NoUpdateFound))
            }
            return@dispatchUpdate
        }

        updateState {
            copy(
                dialog = baseDialog.copy(
                    state = GithubUpdateDialogState.UpdateFound(
                        file = release,
                        newSha = newSha,
                        oldSha = oldSha
                    )
                )
            )
        }
    }
}