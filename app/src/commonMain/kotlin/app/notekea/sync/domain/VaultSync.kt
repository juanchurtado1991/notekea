package app.notekea.sync.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.StateFlow

interface VaultSync {
    val status: StateFlow<SyncStatus>

    /**
     * Files a commit left out for their size (over 100 MB, which no Git host takes) that the person was not told of
     * yet; they stay in the vault, unsynced.
     */
    val leftOut: StateFlow<List<RelativePath>>

    /** The person read which files were left out: [leftOut] is empty until a commit leaves out another. */
    suspend fun acknowledgeLeftOut()

    /** The vault opened: syncs as its settings say until [stop]; nothing for a vault that does not sync. */
    fun start()

    /** The vault closed. */
    fun stop()

    suspend fun syncNow()

    /** Connects the vault to [remote], keeping its secret in the keychain; an open vault starts syncing. */
    suspend fun connect(
        remote: RemoteAddress,
        isAuto: Boolean = true,
        intervalMinutes: Int = SyncSettings.DEFAULT_INTERVAL_MINUTES
    ): Outcome<Unit, SyncError>

    /** Ends syncing: the settings and the token go; the folder and its history stay as they are. */
    suspend fun disconnect()

    suspend fun change(settings: SyncSettings)

    suspend fun resolve(note: RelativePath, choice: ConflictChoice)

    suspend fun repair(choice: RepairChoice)
}
