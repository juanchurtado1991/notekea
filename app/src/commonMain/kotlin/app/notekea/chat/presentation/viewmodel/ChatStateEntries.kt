package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatState

internal fun ChatState.entryOf(id: Long): ChatEntry? = entries.firstOrNull { it.id == id }

internal fun ChatState.withEntry(id: Long, change: (ChatEntry) -> ChatEntry): ChatState = copy(
    entries.map {
        if (it.id == id) it.changedBy(change) else it
    }
)
