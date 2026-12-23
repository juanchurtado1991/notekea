package app.notekea.chat.domain.tools.reading

import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.DistinctCalls
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.chat.domain.writing.TextParts
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * What long notes or documents say about a question, read part by part in separate calls, so the turn's context gets
 * only what matters of each part.
 */
class DigestTool(
    private val llmEngine: LlmEngine,
    noteTextCache: NoteTextCache
) : ChatTool,
    DistinctCalls {
    private val opener = NoteOpener(noteTextCache)

    override val name = NAME

    override val description =
        "the names of long notes or documents and a question; you get what each says about it, read to its end."

    override val arguments = listOf(
        ToolArgument(NOTES, isList = true),
        ToolArgument(QUESTION)
    )

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.list(name = NOTES).joinToString { context.shownName(it) }

    // The same notes asked another question are read again: what they say about it is another answer.
    override suspend fun sameAs(
        call: ToolCall,
        context: ToolContext
    ): String = "${targetOf(call, context)}: ${call.text(QUESTION)}"

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val question = call.text(name = QUESTION).ifEmpty { context.task.text }
        val asked = call.list(name = NOTES)
        val names = asked.take(MAX_NOTES)
        if (names.isEmpty()) return ToolResult("digest: name the notes to read.")

        val opened = names.map { name ->
            name to opener.open(name, context)
        }

        val parts = (MAX_PARTS / names.size).coerceAtLeast(1)

        val digests = opened.map { (name, note) ->
            when {
                note == null -> "digest \"$name\": ${context.unseenOf(name)}"
                note.read.text.isBlank() -> "digest \"${note.shown}\": it holds no text.\n${propertiesOf(note)}"
                else -> digestOf(note, question, parts)
            }
        }

        // Said, so the ones left out are not taken for read.
        val unread = asked
            .drop(MAX_NOTES)
            .takeIf { it.isNotEmpty() }
            ?.let { "\n\n(Not read, $MAX_NOTES at a time: ${it.joinToString()}. Digest them in another call.)" }
            .orEmpty()

        return ToolResult(digests.joinToString("\n\n") + unread)
    }

    private suspend fun digestOf(
        note: OpenedNote,
        question: String,
        parts: Int
    ): String = coroutineScope {
        val all = TextParts.of(note.read.text)

        val said = all
            .take(n = parts)
            .map { part ->
                async { saidOf(note, question, part) }
            }.awaitAll()

        val read = said.filterNotNull()

        val failed = (said.size - read.size)
            .takeIf { it > 0 }
            ?.let { "\n($it of its parts could not be read, as the model failed: digest it again.)" }
            .orEmpty()

        val unread = (all.size - parts)
            .takeIf { it > 0 }
            ?.let { "\n(Its last $it parts were not read: digest it alone to read them.)" }
            .orEmpty()

        "digest \"${note.shown}\" (${read.size} parts read):\n${propertiesOf(note)}" +
            read.filter { it.isNotBlank() }.joinToString("\n") + failed + unread
    }

    // Its properties as written, as read gives them: "summarize all my book notes" gives each book its author and its
    // rating, which only the properties hold.
    private fun propertiesOf(note: OpenedNote): String = NoteProperties.linesOf(note.note)

    // What a part says; null when the model failed on it, so one part that fails does not end the whole turn.
    private suspend fun saidOf(note: OpenedNote, question: String, part: String): String? {
        val text = ModelQuestion.replyOf(
            llmEngine,
            WritePrompt.digest(question, note.shown, part),
            GenerationOptions(DIGEST_TOKENS, TEMPERATURE)
        )

        return text?.trim()
    }

    companion object {
        const val NAME = "digest"
        const val NOTES = "notes"
        const val QUESTION = "question"
        private const val MAX_NOTES = 6
        private const val MAX_PARTS = 12
        private const val DIGEST_TOKENS = 220
        private const val TEMPERATURE = 0.3f
    }
}
