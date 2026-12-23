package app.notekea.sync.data

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictChoice
import app.notekea.sync.domain.GitRepository
import app.notekea.sync.domain.RemoteAddress
import app.notekea.sync.domain.RepairChoice
import app.notekea.sync.domain.SyncError
import app.notekea.sync.domain.SyncSettings
import app.notekea.sync.domain.SyncSettingsStore
import app.notekea.sync.domain.SyncStatus
import app.notekea.sync.domain.TokenStore
import app.notekea.sync.domain.VaultEdits
import app.notekea.sync.domain.VaultSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * One vault's sync while it is open: a pull on open and every interval, a commit [commitAfter] the last edit then a
 * pull and a push, one cycle at a time; offline it waits silently, a refused token or a conflict shows in [status].
 * With automatic sync off only [status] follows the vault, and nothing moves until [syncNow].
 */
@OptIn(FlowPreview::class)
class SyncEngine(
    private val vaultPath: String,
    private val repository: GitRepository,
    private val tokens: TokenStore,
    private val settingsStore: SyncSettingsStore,
    private val edits: VaultEdits,
    private val scope: CoroutineScope,
    private val commitAfter: Duration = 10.seconds
) : VaultSync {
    private val mutableStatus = MutableStateFlow<SyncStatus>(SyncStatus.NotConfigured)
    private val mutableLeftOut = MutableStateFlow<List<RelativePath>>(emptyList())
    private val cycle = Mutex()
    private val notice = Mutex()

    // Null while the vault is closed: what changes its settings then starts nothing.
    private var running: Job? = null

    override val status: StateFlow<SyncStatus> = mutableStatus.asStateFlow()

    override val leftOut: StateFlow<List<RelativePath>> = mutableLeftOut.asStateFlow()

    override suspend fun acknowledgeLeftOut() = notice.withLock {
        repository.acknowledgeLeftOut(vaultPath, mutableLeftOut.value)
        mutableLeftOut.value = repository.leftOut(vaultPath)
    }

    // Whatever committed (a cycle, connecting, settling a conflict) may have left a file out: read after each.
    private suspend fun readLeftOut() = notice.withLock {
        mutableLeftOut.value = repository.leftOut(vaultPath)
    }

    override fun start() {
        stop()

        running = scope.launch {
            // Also for a vault that does not sync: its first connection may have been cut short.
            val settings = cycle.withLock {
                settingsStore.read(vaultPath).also { repository.takeBack(vaultPath, it?.remoteUrl) }
            }

            if (settings == null) return@launch

            launch {
                edits
                    .of(vaultPath = vaultPath)
                    .debounce(timeout = commitAfter)
                    .collect { syncIfAuto() }
            }

            syncIfAuto()
            tick()
        }
    }

    override fun stop() {
        running?.cancel()
        running = null
    }

    private fun restartIfOpen() {
        if (running != null) start()
    }

    override suspend fun syncNow() {
        cycle.withLock {
            // Read once its turn comes: the vault may have been disconnected while it waited.
            val settings = settingsStore.read(vaultPath)

            if (settings == null) {
                mutableStatus.value = NOT_SET
                return
            }

            val before = mutableStatus.value
            mutableStatus.value = SyncStatus.Syncing

            // Whatever ends the cycle (stopped half way, or something thrown), the ring stops turning.
            try {
                if (isInterrupted()) return
                val token = tokens.read(settings.remoteUrl)
                val error = SyncCycle.run(repository, vaultPath, token)
                mutableStatus.value = error?.let { statusOf(it) } ?: settled()
            } finally {
                if (mutableStatus.value == SyncStatus.Syncing) mutableStatus.value = before
                readLeftOut()
            }
        }
    }

    override suspend fun connect(
        remote: RemoteAddress,
        isAuto: Boolean,
        intervalMinutes: Int
    ): Outcome<Unit, SyncError> = cycle
        .withLock {
            val before = mutableStatus.value
            mutableStatus.value = SyncStatus.Syncing
            val earlier = tokens.read(remote.url)
            var isConnected = false

            // Whatever ends connecting (a token that could not be saved, or something else thrown), the ring stops
            // turning and the status is what it was, as a cycle's is.
            try {
                // Connecting commits the vault as it is: never Git's conflict marks, sent from there to every device.
                if (isInterrupted()) return@withLock Outcome.Failure(SyncError.Interrupted)

                remote.secret?.let { tokens.save(remote.url, it) }

                val connected = repository.connect(vaultPath, remote.url, remote.secret ?: earlier) {
                    settingsStore.write(vaultPath, SyncSettings(remote.url, isAuto, intervalMinutes))
                    isConnected = true
                }

                readLeftOut()

                when (connected) {
                    is Outcome.Success -> {
                        mutableStatus.value = settled()
                        Outcome.Success(Unit)
                    }

                    is Outcome.Failure -> {
                        // A token just typed that the remote refused is not kept: left there it would be sent again
                        // when the field was later left empty.
                        val isRefused = remote.secret != null && connected.error == SyncError.AuthFailed
                        if (isRefused) tokens.delete(remote.url)
                        mutableStatus.value = statusOf(connected.error)
                        Outcome.Failure(connected.error)
                    }
                }
            } finally {
                if (mutableStatus.value == SyncStatus.Syncing) mutableStatus.value = before

                // A token typed is known to be good only once it connected: until then the one saved before stays.
                val isUnproven = remote.secret != null && !isConnected
                if (isUnproven && earlier != null) putBack(remote.url, earlier)

                // Also when cancelled once the settings were written. It waits for this one's turn to end.
                if (isConnected) restartIfOpen()
            }
        }

    // Also when connecting was cancelled half way.
    private suspend fun putBack(url: String, token: String) = withContext(NonCancellable) { tokens.save(url, token) }

    override suspend fun disconnect() {
        // Not [stop]: the vault is still open, and connecting it again starts its sync.
        running?.cancel()

        // After a sync asked for by hand, which stopping does not end and which would write its own status.
        cycle.withLock {
            settingsStore.read(vaultPath)?.let { tokens.delete(it.remoteUrl) }
            settingsStore.write(vaultPath, null)
            mutableStatus.value = NOT_SET
        }
    }

    override suspend fun change(settings: SyncSettings) {
        settingsStore.write(vaultPath, settings)
        restartIfOpen()
    }

    override suspend fun resolve(note: RelativePath, choice: ConflictChoice) {
        val resolved = cycle.withLock {
            // Settling a conflict commits the vault: the merge cut short is repaired first.
            if (isInterrupted()) return

            repository
                .resolve(vaultPath = vaultPath, note = note, choice = choice)
                .also { readLeftOut() }
        }

        // A conflict that could not be settled says why, as a repair that failed does.
        if (resolved is Outcome.Failure) {
            mutableStatus.value = statusOf(resolved.error)
            return
        }

        syncIfAuto()
    }

    override suspend fun repair(choice: RepairChoice) {
        val repaired = cycle.withLock { repository.repair(vaultPath, choice) }

        // A repair that failed says why, rather than the vault showing as interrupted again with no reason.
        if (repaired is Outcome.Failure) {
            mutableStatus.value = statusOf(repaired.error)
            return
        }

        syncIfAuto()
    }

    private suspend fun tick() {
        while (scope.isActive) {
            val settings = settingsStore.read(vaultPath) ?: return
            delay(settings.intervalMinutes.minutes)
            if (settings.isAuto) syncNow()
        }
    }

    private suspend fun syncIfAuto() {
        if (settingsStore.read(vaultPath)?.isAuto == true) syncNow() else readStatus()
    }

    private suspend fun readStatus() = cycle.withLock {
        // Read once its turn comes: the vault may have been disconnected while it waited.
        val isConfigured = settingsStore.read(vaultPath) != null
        mutableStatus.value = if (isConfigured) settled() else NOT_SET
        if (isConfigured) readLeftOut()
    }

    /**
     * True, and the status says so, for a vault left in the middle of a merge or a rebase: nothing is committed then,
     * as a commit would hold Git's conflict marks.
     */
    private suspend fun isInterrupted(): Boolean {
        val unfinished = repository.unfinished(vaultPath) ?: return false
        mutableStatus.value = SyncStatus.Interrupted(unfinished.changedHere)
        return true
    }

    /** Where the vault stands once a cycle went through: a conflict, changes not pushed, or up to date. */
    private suspend fun settled(): SyncStatus {
        repository.unfinished(vaultPath)?.let {
            return SyncStatus.Interrupted(it.changedHere)
        }

        val conflicts = repository.conflicts(vaultPath)
        if (conflicts.isNotEmpty()) return SyncStatus.Conflict(conflicts)

        val pending = repository.pendingChanges(vaultPath)

        return if (pending > 0) SyncStatus.Pending(pending) else SyncStatus.UpToDate
    }

    private suspend fun statusOf(error: SyncError): SyncStatus = when (error) {
        SyncError.AuthFailed -> {
            SyncStatus.AuthFailed
        }

        SyncError.Offline -> {
            SyncStatus.Offline
        }

        SyncError.BadAddress -> {
            SyncStatus.Failed(BAD_ADDRESS)
        }

        SyncError.Interrupted -> {
            val unfinished = repository.unfinished(vaultPath)
            SyncStatus.Interrupted(unfinished?.changedHere.orEmpty())
        }

        is SyncError.Failed -> {
            repository
                .conflicts(vaultPath = vaultPath)
                .takeIf { it.isNotEmpty() }
                ?.let { SyncStatus.Conflict(it) }
                ?: SyncStatus.Failed(error.message)
        }
    }

    private companion object {
        val NOT_SET = SyncStatus.NotConfigured
        const val BAD_ADDRESS = "This is not the address of a Git repository"
    }
}
