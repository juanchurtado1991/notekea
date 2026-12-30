package app.notekea.feature.chat.domain.answer

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf
import app.notekea.feature.chat.domain.prompt.OverviewKind

internal class VaultAskReader(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    suspend fun askOf(question: String, notes: Collection<NoteEntry>): VaultAsk {
        val reply = replyOf(OverviewKind.messagesOf(question), OverviewKind.SCHEMA)

        val kinds = OverviewKind.of(reply)
        if (kinds != listOf(OverviewKind.FOLDERS)) return VaultAsk(kinds)

        // Asked for one folder, only its notes are given: given the whole map, the 12B lays out every folder.
        val folder = folderOf(question, notes) ?: return VaultAsk(kinds)
        return VaultAsk(listOf(OverviewKind.ONE_FOLDER), folder)
    }

    private suspend fun folderOf(question: String, notes: Collection<NoteEntry>): String? {
        val words = wordsOf(question)

        val named = notes
            .flatMap { it.folders }
            .distinct()
            .filter { folder ->
                wordsOf(text = folder.substringAfterLast('/')) in words
            }.sorted()

        if (named.isEmpty()) return null

        val reply = replyOf(OverviewKind.folderMessagesOf(question, named), OverviewKind.folderSchemaOf(named))

        return OverviewKind.folderOf(named, reply)
    }

    private suspend fun replyOf(messages: List<ChatMessage>, schema: String): Map<String, String>? =
        ModelQuestion.fieldsOf(llmEngine, modelJson, messages, MAX_TOKENS, schema)

    private fun wordsOf(text: String): String = TextFolder
        .words(text = text)
        .joinToString(" ", " ", " ")

    private companion object {
        const val MAX_TOKENS = 48
    }
}
