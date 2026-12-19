package org.adaway.blocklist

import android.database.sqlite.SQLiteException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import org.adaway.sources.SourceSync
import org.adaway.sources.UpdateProgress
import org.adaway.system.DiagnosticLog
import java.util.concurrent.atomic.AtomicBoolean

enum class UpdateError {
    NO_NETWORK,

    /** No network for the app, its access being turned off in its Android settings. */
    APP_NETWORK_BLOCKED,
    DOWNLOAD_FAILED,

    /** Some sources could not be downloaded, the others were applied. */
    SOME_FAILED,
    APPLY_FAILED,
    ;

    /** Whether the final list was computed, so that what follows an apply can go on. */
    val applied get() = this == SOME_FAILED
}

/** How the last successful update ended, told until the next one starts. */
enum class UpdateOutcome { UPDATE_AVAILABLE, NO_UPDATE_FOUND, APPLIED }

/**
 * Runs the source updates and the computation of the final list, one at a time. Requests made
 * from the screens run in the app scope, so they finish even if the user leaves the screen.
 */
class BlockListUpdater(
    private val scope: CoroutineScope,
    private val sourceSync: SourceSync,
    private val compiler: BlockListCompiler,
    private val statusMessages: StatusMessages,
    private val diagnosticLog: DiagnosticLog,
    /** Called after each new final list, for the blocking in use to take it, reconnecting unless in the background. */
    private val onApplied: suspend (reconnect: Boolean) -> Unit,
) {
    private val mutex = Mutex()
    private val startupTasksStarted = AtomicBoolean(false)
    private val mutableProgress = MutableStateFlow<UpdateProgress?>(null)
    private val mutableError = MutableStateFlow<UpdateError?>(null)

    /** The downloads of the sources running, which the user can stop. */
    @Volatile
    private var download: Job? = null

    val progress: StateFlow<UpdateProgress?> = mutableProgress.asStateFlow()

    /** The failure of the last update requested from a screen, until dismissed. */
    val error: StateFlow<UpdateError?> = mutableError.asStateFlow()

    /** Downloads all the enabled sources, then applies. */
    fun requestSync() = launchForScreen { syncAndApply(onlyPending = false, inBackground = false) }

    /**
     * Downloads the sources added or edited since their last read, applies, then runs [andThen]
     * unless it failed or another update was running.
     */
    fun requestApply(andThen: suspend () -> Unit = {}) = launchForScreen {
        exclusive { syncAndApplyNow(onlyPending = true, inBackground = false).also { if (it == null || it.applied) andThen() } }
    }

    /** On the first screen display of the process: reads new sources, or checks for updates. */
    fun runStartupTasks(checkForUpdates: Boolean) {
        if (!startupTasksStarted.compareAndSet(false, true)) return
        scope.launch {
            when {
                sourceSync.hasPendingSources() -> mutableError.value = syncAndApply(onlyPending = true, inBackground = false)
                checkForUpdates -> checkForUpdates()
            }
        }
    }

    /** Stops the downloads of the sources: the list stays as it was, with the sources read so far. */
    fun cancelSync() {
        download?.cancel()
    }

    fun dismissError() {
        mutableError.value = null
    }

    /** Returns null when another update is already running, or when the result cannot be recorded. */
    suspend fun checkForUpdates(): Boolean? = exclusive {
        try {
            sourceSync.check(::publish).also { available ->
                statusMessages.post(StatusMessage.Outcome(if (available) UpdateOutcome.UPDATE_AVAILABLE else UpdateOutcome.NO_UPDATE_FOUND))
            }
        } catch (exception: SQLiteException) {
            diagnosticLog.warn(TAG, "Update check not recorded: $exception")
            null
        }
    }

    /**
     * Returns the error, or null on success or when another update is already running. An update
     * [inBackground] keeps the VPN connected, as no one is waiting for the list to take effect.
     */
    suspend fun syncAndApply(onlyPending: Boolean, inBackground: Boolean): UpdateError? =
        exclusive { syncAndApplyNow(onlyPending, inBackground) }

    private suspend fun syncAndApplyNow(onlyPending: Boolean, inBackground: Boolean): UpdateError? {
        val sync = scope.async { sourceSync.sync(onlyPending, ::publish) }
        download = sync
        val report = try {
            sync.await()
        } catch (_: CancellationException) {
            // Rethrown unless only the downloads were stopped.
            currentCoroutineContext().ensureActive()
            diagnosticLog.info(TAG, "Sources update stopped")
            statusMessages.post(null)
            return null
        } catch (exception: SQLiteException) {
            // The storage is full, for instance.
            diagnosticLog.warn(TAG, "Sources not recorded: $exception")
            statusMessages.post(null)
            return UpdateError.APPLY_FAILED
        } finally {
            download = null
        }
        diagnosticLog.info(TAG, "Sources synchronized: ${report.attempted - report.failed} of ${report.attempted}")
        val syncError = when {
            report.allFailed && report.appBlocked -> UpdateError.APP_NETWORK_BLOCKED
            report.allFailed && report.noNetwork -> UpdateError.NO_NETWORK
            report.allFailed -> UpdateError.DOWNLOAD_FAILED
            report.failed > 0 -> UpdateError.SOME_FAILED
            else -> null
        }
        // The line under the sources card leaves room for the error.
        return (compile(inBackground) ?: syncError)?.also { statusMessages.post(null) }
    }

    private suspend fun compile(inBackground: Boolean): UpdateError? {
        publish(UpdateProgress.Applying)
        try {
            compiler.compile()
        } catch (exception: RuntimeException) {
            diagnosticLog.warn(TAG, "Final list not computed: $exception")
            return UpdateError.APPLY_FAILED
        }
        // Before the blocking takes it, so that its own steps come after.
        statusMessages.post(StatusMessage.Outcome(UpdateOutcome.APPLIED))
        onApplied(!inBackground)
        return null
    }

    private fun launchForScreen(update: suspend () -> UpdateError?) {
        scope.launch { update()?.let { mutableError.value = it } }
    }

    private fun publish(progress: UpdateProgress) {
        mutableProgress.value = progress
        statusMessages.post(StatusMessage.Update(progress))
    }

    private suspend fun <T> exclusive(block: suspend () -> T): T? {
        if (!mutex.tryLock()) return null
        return try {
            block()
        } finally {
            mutableProgress.value = null
            mutex.unlock()
        }
    }

    private companion object {
        const val TAG = "AdAwayUpdate"
    }
}
