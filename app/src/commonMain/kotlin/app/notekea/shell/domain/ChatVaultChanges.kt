package app.notekea.shell.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The chat's actions as they change the vault ([ChatVaultChange]), told to the windows that show it. One for the
 * app: the chat's runner is one for every vault, and each window takes its own vault's changes.
 */
class ChatVaultChanges {
    private val reported = MutableSharedFlow<ChatVaultChange>(extraBufferCapacity = BUFFER)

    val changes: SharedFlow<ChatVaultChange> = reported.asSharedFlow()

    suspend fun report(change: ChatVaultChange) {
        reported.emit(value = change)
    }

    private companion object {
        const val BUFFER = 64
    }
}
