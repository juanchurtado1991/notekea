package app.notekea.chat.domain.answer

import app.notekea.chat.domain.prompt.OverviewKind
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.TextFolder

/**
 * Reads a [VaultAsk] from a message with short calls to the model. A model that fails here fails again at the answer,
 * which says so: a failed or unread reply is a summary of the whole vault.
 */
internal class VaultAskReader(private val llmEngine: LlmEngine) {
    suspend fun askOf(question: String, notes: Collection<NoteEntry>): VaultAsk {
        val reply = replyOf(
            OverviewKind.messagesOf(question),
            OverviewKind.SCHEMA
        )

        val kinds = OverviewKind.of(reply)
        if (kinds != listOf(OverviewKind.FOLDERS)) return VaultAsk(kinds)

        // A layout of one folder is told from that folder's notes alone: given the whole map, the 12B laid out every
        // folder, whatever its prompt said.
        val folder = folderOf(question, notes) ?: return VaultAsk(kinds)
        return VaultAsk(listOf(OverviewKind.ONE_FOLDER), folder)
    }

    // The code finds the folders the message may name, and the model says which it means: "give me ideas to organize
    // my notes" names no folder Ideas.
    private suspend fun folderOf(question: String, notes: Collection<NoteEntry>): String? {
        val words = wordsOf(question)

        val named = notes
            .flatMap { it.folders }
            .distinct()
            .filter { folder ->
                wordsOf(text = folder.substringAfterLast('/')) in words
            }.sorted()

        if (named.isEmpty()) return null

        val reply = replyOf(
            OverviewKind.folderMessagesOf(question, named),
            OverviewKind.folderSchemaOf(named)
        )

        return OverviewKind.folderOf(reply, named)
    }

    private suspend fun replyOf(messages: List<ChatMessage>, schema: String): String = ModelQuestion
        .jsonOf(llmEngine, messages, MAX_TOKENS, schema)
        .orEmpty()

    // Between spaces, so a name is found only as whole words.
    private fun wordsOf(text: String): String = TextFolder
        .words(text = text)
        .joinToString(" ", " ", " ")

    private companion object {
        const val MAX_TOKENS = 48
    }
}
