package app.notekea.feature.chat.domain

import app.notekea.feature.chat.domain.conversation.Conversation

class FakeChatHistoryStore : ChatHistoryStore {
    val turns = mutableMapOf<String, List<ChatTurn>>()
    val kept = mutableMapOf<String, Conversation>()

    override suspend fun load(vaultPath: String): Conversation =
        kept[vaultPath] ?: Conversation(turns[vaultPath].orEmpty())

    override suspend fun save(vaultPath: String, conversation: Conversation) {
        turns[vaultPath] = conversation.turns
        kept[vaultPath] = conversation
    }

    override suspend fun clear(vaultPath: String) {
        turns.remove(vaultPath)
        kept.remove(vaultPath)
    }
}
