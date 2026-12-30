package app.notekea.chat.domain

import app.notekea.chat.domain.conversation.Conversation

interface ChatHistoryStore {
    suspend fun load(vaultPath: String): Conversation

    suspend fun save(vaultPath: String, conversation: Conversation)

    suspend fun clear(vaultPath: String)
}
