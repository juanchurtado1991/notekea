package app.notekea.chat.domain.answer

import app.notekea.chat.domain.prompt.OverviewKind
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.TextFolder

/** What a message asks of the whole vault: its [kinds], and the one [folder] it asks to lay out, null for all. */
internal data class VaultAsk(
    val kinds: List<OverviewKind>,
    val folder: String? = null
)

/**
 * Reads a [VaultAsk] from a message with short calls to the model. A model that fails here fails again at the answer,
 * which says so: a failed or unread reply is a summary of the whole vault.
 */
internal class VaultAskReader(private val llmEngine: LlmEngine) {
    suspend fun askOf(question: String, notes: Collection<NoteEntry>): VaultAsk {
        val reply = replyOf(
            messages = OverviewKind.messagesOf(question = question),
            schema = OverviewKind.SCHEMA
        )

        val kinds = OverviewKind.of(reply = reply)
        if (kinds != listOf(OverviewKind.FOLDERS)) return VaultAsk(kinds = kinds)

        // A layout of one folder is told from that folder's notes alone: given the whole map, the 12B laid out every
        // folder, whatever its prompt said (suite3 33).
        val folder = folderOf(question = question, notes = notes) ?: return VaultAsk(kinds = kinds)
        return VaultAsk(kinds = listOf(OverviewKind.ONE_FOLDER), folder = folder)
    }

    // The code finds the folders the message may name, and the model says which it means: "give me ideas to organize
    // my notes" names no folder Ideas.
    private suspend fun folderOf(question: String, notes: Collection<NoteEntry>): String? {
        val words = wordsOf(text = question)

        val named = notes
            .flatMap { it.folders }
            .distinct()
            .filter { folder ->
                wordsOf(text = folder.substringAfterLast(delimiter = '/')) in words
            }
            .sorted()

        if (named.isEmpty()) return null

        val reply = replyOf(
            messages = OverviewKind.folderMessagesOf(question = question, folders = named),
            schema = OverviewKind.folderSchemaOf(folders = named)
        )

        return OverviewKind.folderOf(reply = reply, folders = named)
    }

    private suspend fun replyOf(messages: List<ChatMessage>, schema: String): String = try {
        ReplyText.of(
            llmEngine = llmEngine,
            messages = messages,
            options = GenerationOptions(
                maxTokens = MAX_TOKENS,
                temperature = 0f,
                jsonSchema = schema
            )
        )
    } catch (_: LlmException) {
        ""
    }

    // Between spaces, so a name is found only as whole words.
    private fun wordsOf(text: String): String = TextFolder
        .fold(text = text)
        .lowercase()
        .split(NOT_WORD)
        .filter { it.isNotEmpty() }
        .joinToString(separator = " ", prefix = " ", postfix = " ")

    private companion object {
        const val MAX_TOKENS = 48
        val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}]+")
    }
}
