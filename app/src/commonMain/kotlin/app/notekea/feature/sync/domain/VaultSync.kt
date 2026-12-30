package app.notekea.feature.sync.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import kotlinx.coroutines.flow.StateFlow

interface VaultSync {
    val status: StateFlow<SyncStatus>

    /** Files over 100 MB, which no Git host takes, are left out of commits and stay in the vault unsynced. */
    val leftOut: StateFlow<List<RelativePath>>

    suspend fun acknowledgeLeftOut()

    /** Files ignored until the vault's rules changed. They stay on this computer unless the person shares them. */
    val keptHere: StateFlow<List<RelativePath>>

    suspend fun acknowledgeKeptHere(isShared: Boolean)

    /** Whether our version of a note in conflict was never shared. */
    suspend fun isKeptHere(note: RelativePath): Boolean

    /** The system's keychain refused the token, which is known only until the app closes. */
    val isTokenUnkept: StateFlow<Boolean>

    fun acknowledgeToken()

    fun start()

    fun stop()

    suspend fun syncNow()

    suspend fun connect(
        remote: RemoteAddress,
        isAuto: Boolean = true,
        intervalMinutes: Int = SyncSettings.DEFAULT_INTERVAL_MINUTES
    ): Outcome<Unit, SyncError>

    suspend fun disconnect()

    suspend fun change(settings: SyncSettings)

    suspend fun resolve(note: RelativePath, choice: ConflictChoice)

    suspend fun settleGone(notes: List<RelativePath>, choice: GoneChoice)

    suspend fun repair(choice: RepairChoice)
}
