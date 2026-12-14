package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatState

// The chat with its entry [id] changed by [change]; every other entry stays as it was.
internal fun ChatState.withEntry(id: Long, change: (ChatEntry) -> ChatEntry): ChatState = copy(
    entries = entries.map {
        if (it.id == id) it.changedBy(change = change) else it
    }
)
