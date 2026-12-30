package app.notekea.shell.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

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
