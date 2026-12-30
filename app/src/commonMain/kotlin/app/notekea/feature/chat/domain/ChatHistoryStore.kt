package app.notekea.feature.chat.domain

import app.notekea.feature.chat.domain.conversation.Conversation

interface ChatHistoryStore {
    suspend fun load(vaultPath: String): Conversation

    suspend fun save(vaultPath: String, conversation: Conversation)

    suspend fun clear(vaultPath: String)
}
