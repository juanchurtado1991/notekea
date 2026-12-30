package app.notekea.feature.chat.domain.tools.reading

import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult

class OutlineTool(noteTextCache: NoteTextCache) : ChatTool {
    private val opener = NoteOpener(noteTextCache)

    override val name = NAME

    override val description =
        "a note's name; you get its headings and how many words each part holds, to read only the part needed."

    override val arguments = listOf(ToolArgument(NOTE))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = context.shownName(call.text(NOTE))

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val name = call.text(NOTE)

        // Outlining is not reading: headings alone must not mark the note as read.
        val note = opener.open(
            name,
            context,
            false
        ) ?: return ToolResult("outline \"$name\": ${context.unseenOf(name)}")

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
            ?.let { ", with its attached ${it.joinToString { path -> path.name }}" }
            .orEmpty()

        return ToolResult("outline \"${note.shown}\" (${TextOutline.wordsIn(text)} words$with):\n$lines")
    }

    companion object {
        const val NAME = "outline"
        const val NOTE = "note"
        private const val BEFORE = "(before the first heading)"
    }
}
