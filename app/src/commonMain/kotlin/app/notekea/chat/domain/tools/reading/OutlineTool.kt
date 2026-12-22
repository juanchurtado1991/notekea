package app.notekea.chat.domain.tools.reading

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.core.notes.domain.NoteTextCache

/**
 * A note's headings and how long each part is, with the documents attached to it: what a long note holds, seen
 * before reading any of it, so only the part that matters is read (`docs/agent-loop.md`, step 4).
 */
class OutlineTool(noteTextCache: NoteTextCache) : ChatTool {
    private val opener = NoteOpener(noteTextCache)

    override val name = NAME

    override val description =
        "a note's name; you get its headings and how many words each part holds, to read only the part needed."

    override val arguments = listOf(ToolArgument(NOTE))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String {
        val named = call.text(NOTE)
        return context.pathOf(named) ?: named
    }

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val name = call.text(NOTE)

        // Its headings are no reading of what it says: Dune outlined is not summarized as "a book".
        val note = opener.open(
            name,
            context,
            false
        ) ?: return ToolResult("outline \"$name\": no note of that name.")

        val text = note.read.text
        if (text.isBlank()) return ToolResult("outline \"${note.shown}\": it holds no text.")

        val parts = TextOutline.of(text)

        val lines = parts.joinToString("\n") { part ->
            val words = TextOutline.wordsIn(part.textIn(text))
            val indent = "  ".repeat((part.level - 1).coerceAtLeast(0))
            val heading = part.heading.ifEmpty { BEFORE }
            "$indent- $heading ($words words)"
        }

        val with = note
            .read
            .attached
            .takeIf { it.isNotEmpty() }
            ?.let { ", with its attached ${it.joinToString()}" }
            .orEmpty()

        return ToolResult(
            "outline \"${note.shown}\" (${TextOutline.wordsIn(text)} words$with):\n$lines"
        )
    }

    companion object {
        const val NAME = "outline"
        const val NOTE = "note"
        private const val BEFORE = "(before the first heading)"
    }
}
