package app.notekea.feature.sync.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import kotlinx.coroutines.flow.MutableStateFlow

class FakeVaultSync : VaultSync {
    override val status = MutableStateFlow<SyncStatus>(SyncStatus.NotConfigured)
    override val leftOut = MutableStateFlow<List<RelativePath>>(emptyList())
    override val keptHere = MutableStateFlow<List<RelativePath>>(emptyList())
    override val isTokenUnkept = MutableStateFlow(false)
    val calls = mutableListOf<String>()
    var connectFailure: SyncError? = null

    override suspend fun acknowledgeLeftOut() {
        calls += "acknowledge"
        leftOut.value = emptyList()
    }

    override suspend fun acknowledgeKeptHere(isShared: Boolean) {
        calls += "acknowledge kept here"
        keptHere.value = emptyList()
    }

    var privateNotes: Set<RelativePath> = emptySet()

    override suspend fun isKeptHere(note: RelativePath): Boolean = note in privateNotes

    override fun acknowledgeToken() {
        calls += "acknowledge token"
        isTokenUnkept.value = false
    }

    override suspend fun settleGone(notes: List<RelativePath>, choice: GoneChoice) {
        calls += "settle gone ${notes.joinToString { it.value }} $choice"
    }

    override fun start() {
        calls += "start"
    }

    override fun stop() {
        calls += "stop"
    }

    override suspend fun syncNow() {
        calls += "sync"
    }

    override suspend fun connect(
        remote: RemoteAddress,
        isAuto: Boolean,
        intervalMinutes: Int
    ): Outcome<Unit, SyncError> {
        calls += "connect ${remote.url} ${remote.secret}"
        return connectFailure?.let { Outcome.Failure(it) } ?: Outcome.Success(Unit)
    }

    override suspend fun disconnect() {
        calls += "disconnect"
    }

    override suspend fun change(settings: SyncSettings) {
        calls += "change"
    }

    override suspend fun resolve(note: RelativePath, choice: ConflictChoice) {
        calls += "resolve ${note.value} $choice"
    }

    override suspend fun repair(choice: RepairChoice) {
        calls += "repair $choice"
    }
}
