package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.GitRepository
import app.notekea.feature.sync.domain.GoneChoice
import app.notekea.feature.sync.domain.RemoteAddress
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.SyncError
import app.notekea.feature.sync.domain.SyncSettings
import app.notekea.feature.sync.domain.SyncSettingsStore
import app.notekea.feature.sync.domain.SyncStatus
import app.notekea.feature.sync.domain.TokenStore
import app.notekea.feature.sync.domain.VaultEdits
import app.notekea.feature.sync.domain.VaultSync
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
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
    private val mutableKeptHere = MutableStateFlow<List<RelativePath>>(emptyList())
    private val cycle = Mutex()
    private val notice = Mutex()

    private var running: Job? = null
    private var secondLook: Job? = null

    override val status: StateFlow<SyncStatus> = mutableStatus.asStateFlow()

    override val leftOut: StateFlow<List<RelativePath>> = mutableLeftOut.asStateFlow()

    override val keptHere: StateFlow<List<RelativePath>> = mutableKeptHere.asStateFlow()

    private val mutableTokenUnkept = MutableStateFlow(false)

    override val isTokenUnkept: StateFlow<Boolean> = mutableTokenUnkept.asStateFlow()

    override fun acknowledgeToken() {
        mutableTokenUnkept.value = false
    }

    override suspend fun acknowledgeLeftOut() = notice.withLock {
        repository.acknowledgeLeftOut(vaultPath, mutableLeftOut.value)
        mutableLeftOut.value = repository.leftOut(vaultPath)
    }

    override suspend fun acknowledgeKeptHere(isShared: Boolean) = notice.withLock {
        repository.acknowledgeKeptHere(vaultPath, mutableKeptHere.value, isShared)
        mutableKeptHere.value = repository.keptHere(vaultPath)
    }

    override suspend fun isKeptHere(note: RelativePath): Boolean = repository.isKeptHere(vaultPath, note)

    private suspend fun readNotices() = notice.withLock {
        mutableLeftOut.value = repository.leftOut(vaultPath)
        mutableKeptHere.value = repository.keptHere(vaultPath)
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
        secondLook?.cancel()
    }

    private fun restartIfOpen() {
        if (running != null) start()
    }

    override suspend fun syncNow() = toTheEnd { sync() }

    // Asked for in a screen, and closing it must not leave it half done with nothing said.
    private suspend fun toTheEnd(action: suspend () -> Unit) = scope.async { action() }.await()

    private suspend fun sync() {
        cycle.withLock {
            // Read once its turn comes: the vault may have been disconnected while it waited.
            val settings = settingsStore.read(vaultPath)

            if (settings == null) {
                mutableStatus.value = NOT_SET
                return
            }

            val before = mutableStatus.value
            var found: SyncStatus? = null
            mutableStatus.value = SyncStatus.Syncing

            try {
                if (isInterrupted()) return
                val token = tokens.read(settings.remoteUrl)
                val error = SyncCycle.run(repository, vaultPath, token)
                found = error?.let { statusOf(it) } ?: looked(before)
            } finally {
                if (mutableStatus.value == SyncStatus.Syncing) mutableStatus.value = found ?: before
                readNotices()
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
            var found: SyncStatus? = null
            mutableStatus.value = SyncStatus.Syncing
            val earlier = tokens.read(remote.url)
            var isConnected = false

            try {
                // Connecting commits the vault as it is, which must never send Git's conflict marks to every device.
                if (isInterrupted()) return@withLock Outcome.Failure(SyncError.Interrupted)

                remote.secret?.let { tokens.save(remote.url, it) }

                val connected = repository.connect(vaultPath, remote.url, remote.secret ?: earlier) {
                    settingsStore.write(vaultPath, SyncSettings(remote.url, isAuto, intervalMinutes))
                    isConnected = true
                }

                readNotices()

                when (connected) {
                    is Outcome.Success -> {
                        mutableTokenUnkept.value = tokens.isUnkept(remote.url)
                        found = looked(before)
                        Outcome.Success(Unit)
                    }

                    is Outcome.Failure -> {
                        // A refused token is not kept, or it would be sent again when the field is later left empty.
                        val isRefused = remote.secret != null && connected.error == SyncError.AuthFailed
                        if (isRefused) tokens.delete(remote.url)
                        mutableStatus.value = statusOf(connected.error)
                        Outcome.Failure(connected.error)
                    }
                }
            } finally {
                if (mutableStatus.value == SyncStatus.Syncing) mutableStatus.value = found ?: before

                // A typed token is proven only once it connected; until then the saved one stays.
                val isUnproven = remote.secret != null && !isConnected
                if (isUnproven && earlier != null) putBack(remote.url, earlier)

                if (isConnected) restartIfOpen()
            }
        }

    private suspend fun putBack(url: String, token: String) = withContext(NonCancellable) { tokens.save(url, token) }

    override suspend fun disconnect() = toTheEnd { leave() }

    private suspend fun leave() {
        // Not `stop`: the vault is still open, and connecting it again starts its sync.
        running?.cancel()

        // Waits for a manual sync, which stopping does not end and which would write its own status.
        cycle.withLock {
            settingsStore.read(vaultPath)?.let { tokens.delete(it.remoteUrl) }
            settingsStore.write(vaultPath, null)
            acknowledgeToken()
            mutableStatus.value = NOT_SET
            repository.leave(vaultPath)
        }
    }

    override suspend fun change(settings: SyncSettings) {
        settingsStore.write(vaultPath, settings)
        restartIfOpen()
    }

    override suspend fun resolve(note: RelativePath, choice: ConflictChoice) {
        val resolved = cycle.withLock {
            // Settling a conflict commits the vault, so a cut-short merge is repaired first.
            if (isInterrupted()) return

            repository
                .resolve(vaultPath = vaultPath, note = note, choice = choice)
                .also { readNotices() }
        }

        if (resolved is Outcome.Failure) {
            mutableStatus.value = statusOf(resolved.error)
            return
        }

        syncIfAuto()
    }

    override suspend fun settleGone(notes: List<RelativePath>, choice: GoneChoice) {
        val settled = cycle.withLock {
            if (isInterrupted()) return
            repository.settleGone(vaultPath, notes, choice)
        }

        if (settled is Outcome.Failure) {
            mutableStatus.value = statusOf(settled.error)
            return
        }

        // Answered by hand, so it goes on also in a vault that syncs only by hand.
        sync()
    }

    override suspend fun repair(choice: RepairChoice) {
        val repaired = cycle.withLock { repository.repair(vaultPath, choice) }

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
            if (settings.isAuto) {
                sync()
            } else if (isUnread(mutableStatus.value)) {
                readStatus()
            }
        }
    }

    private suspend fun syncIfAuto() {
        if (settingsStore.read(vaultPath)?.isAuto == true) sync() else readStatus()
    }

    private suspend fun readStatus() = cycle.withLock {
        // Read once its turn comes: the vault may have been disconnected while it waited.
        val isConfigured = settingsStore.read(vaultPath) != null
        mutableStatus.value = if (isConfigured) looked(mutableStatus.value) else NOT_SET
        if (isConfigured) readNotices()
    }

    /** Nothing is committed mid-merge or mid-rebase, as the commit would hold Git's conflict marks. */
    private suspend fun isInterrupted(): Boolean {
        val unfinished = repository.unfinished(vaultPath) ?: return false
        mutableStatus.value = SyncStatus.Interrupted(unfinished.changedHere)
        return true
    }

    /**
     * A file being saved is there an instant later, so what could not be read is told once a second look fails too. It
     * shows as syncing until then: neither up to date nor an alarm.
     */
    private suspend fun looked(before: SyncStatus): SyncStatus {
        val found = settled()
        if (!isUnread(found) || isUnread(before)) return found

        secondLook?.cancel()

        // Outside the cycle, which a click on Sync now or an edit may need meanwhile.
        secondLook = scope.launch {
            delay(commitAfter)

            // Under the lock nothing syncs, so it is still in doubt: a sync made meanwhile left another status.
            cycle.withLock {
                if (mutableStatus.value == SyncStatus.Syncing) mutableStatus.value = settled()
            }
        }

        return SyncStatus.Syncing
    }

    private fun isUnread(status: SyncStatus): Boolean =
        status is SyncStatus.Unknown || status is SyncStatus.FolderUnreadable

    private suspend fun settled(): SyncStatus {
        repository.unfinished(vaultPath)?.let {
            return SyncStatus.Interrupted(it.changedHere)
        }

        val conflicts = repository.conflicts(vaultPath)
        if (conflicts.isNotEmpty()) return SyncStatus.Conflict(conflicts)

        val unread = repository.unread(vaultPath)
        if (unread.isNotEmpty()) return SyncStatus.FilesUnread(unread)

        return when (val pending = repository.pendingChanges(vaultPath)) {
            is Outcome.Success -> if (pending.value > 0) SyncStatus.Pending(pending.value) else SyncStatus.UpToDate
            is Outcome.Failure -> unknownBy(pending.error)
        }
    }

    private suspend fun unknownBy(error: SyncError): SyncStatus {
        val status = statusOf(error)
        return if (status is SyncStatus.Failed) SyncStatus.Unknown(error) else status
    }

    private suspend fun statusOf(error: SyncError): SyncStatus = when (error) {
        SyncError.AuthFailed -> {
            SyncStatus.AuthFailed
        }

        SyncError.Offline -> {
            SyncStatus.Offline
        }

        SyncError.Interrupted -> {
            val unfinished = repository.unfinished(vaultPath)
            SyncStatus.Interrupted(unfinished?.changedHere.orEmpty())
        }

        is SyncError.FolderUnreadable -> {
            SyncStatus.FolderUnreadable(error.folder)
        }

        is SyncError.NotesGone -> {
            SyncStatus.NotesGone(error.notes)
        }

        else -> {
            repository
                .conflicts(vaultPath = vaultPath)
                .takeIf { it.isNotEmpty() }
                ?.let { SyncStatus.Conflict(it) }
                ?: SyncStatus.Failed(error)
        }
    }

    private companion object {
        val NOT_SET = SyncStatus.NotConfigured
    }
}
