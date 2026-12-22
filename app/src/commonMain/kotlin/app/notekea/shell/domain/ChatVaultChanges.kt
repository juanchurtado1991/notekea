package app.notekea.shell.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The chat's vault changes ([ChatVaultChange]), told to the windows: one for the app, each window taking its own
 * vault's changes.
 */
class ChatVaultChanges {
    private val reported = MutableSharedFlow<ChatVaultChange>(extraBufferCapacity = BUFFER)

    val changes: SharedFlow<ChatVaultChange> = reported.asSharedFlow()

    suspend fun report(change: ChatVaultChange) {
        reported.emit(change)
    }

    private companion object {
        const val BUFFER = 64
    }
}
