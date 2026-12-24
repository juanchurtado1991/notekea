package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.reading.NoteOpener
import app.notekea.chat.domain.tools.reading.TextOutline
import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.chat.domain.writing.ReadNote
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache

/**
 * A note's text with that of its attached documents; what a turn reads is what a note it writes is written from. A note
 * with no text is said, never written from.
 */
class ReadTool(private val noteTextCache: NoteTextCache) : ChatTool {
    private val opener = NoteOpener(noteTextCache)

    override val name = NAME

    override val description =
        "a note's name; you get its text, with the text of the documents attached to it (a pasted PDF). " +
            "Leave section out to read it whole; with a heading of its outline, only that part of a long note."

    override val arguments = listOf(
        ToolArgument(NOTE),
        ToolArgument(SECTION, false)
    )

    override val effect = ToolEffect.READS

    // A note read is listed by its path in the vault ("Read Recipes/Arepas"), however the model named it.
    override suspend fun targetOf(call: ToolCall, context: ToolContext): String {
        // A section is another read: the same note read by two of its sections is not a call made twice.
        val section = call
            .text(name = SECTION)
            .takeIf { it.isNotEmpty() }
            ?.let { " › $it" }
            .orEmpty()

        return context.shownName(call.text(NOTE)) + section
    }

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val name = call.text(NOTE)

        // The open tab is no note when it is a folder or a view: it reads as a name nothing matches.
        val (note, shown, read) = opener.open(name, context)
            ?: return ToolResult("read \"$name\": ${context.unseenOf(name)}")

        val unread = unreadOf(read)

        val named = listOf(shown)

        if (read.text.isBlank()) {
            return ToolResult("read \"$shown\": $NO_TEXT$unread", true, notes = named)
        }

        val section = call.text(SECTION)

        // A section of a short note is all of it: read by "Highlights", Sprint 44 would hide the points above it.
        val isSection = section.isNotEmpty() && read.text.length > NOTE_CHARS

        if (isSection) {
            return sectionOf(read.text, section, shown)
        }

        val properties = NoteProperties.linesOf(note)

        // Counted here, not by the model, which counts "how many words does Arepas have?" differently each time.
        val words = TextOutline.wordsIn(read.text)

        val more = if (read.text.length > NOTE_CHARS) {
            "\n(Its first $NOTE_CHARS of ${read.text.length} characters. A write_from_notes step that names " +
                "this note reads all of it.)" +
                LongNote.restOf(read.text, context.task.text, NOTE_CHARS)
        } else {
            ""
        }

        val with = read
            .attached
            .takeIf { it.isNotEmpty() }
            ?.let { ", with its attached ${it.joinToString()}" }
            .orEmpty()

        val also = topicOf(note, read.text, context)
        val apart = TicksApart.of(note, context)

        return ToolResult(
            "read \"$shown\" ($words words$with):\n$properties" +
                "${CalloutText.plain(read.text.take(NOTE_CHARS))}$more$unread$also$apart",
            notes = named
        )
    }

    // What the notes on the same topic say in the task's words (`docs/agent-loop.md`, "Figures and topics"): a note's
    // name alone is no reason to read it. Each is given once a turn.
    private suspend fun topicOf(note: NoteEntry, text: String, context: ToolContext): String {
        val topic = TopicNotes.of(note, text, context, noteTextCache)
        val given = topic - context.reads.related.toSet()
        if (given.isEmpty()) return ""

        val said = given.entries.joinToString(prefix = TOPIC, separator = "", postfix = ")") { (path, lines) ->
            // Quoted, as a table's row or a task of another note is none of the note read.
            "\n- ${path.bare()}:" + lines.joinToString("") { "\n  \"$it\"" }
        }

        context.reads.relate(given.keys, said)
        return said
    }

    private fun unreadOf(read: ReadNote): String = read
        .unread
        .takeIf { it.isNotEmpty() }
        ?.let { " It attaches ${it.joinToString()}, which holds no text that can be read." }
        .orEmpty()

    // One part of a long note, by its heading, its subheadings with it; a heading the note lacks gets its headings.
    private fun sectionOf(text: String, section: String, shown: String): ToolResult {
        val parts = TextOutline.of(text)

        val part = TextOutline.find(parts, section)

        if (part == null) {
            val headings = parts
                .filter { it.level > 0 }
                .joinToString { it.heading }
                .ifEmpty { "none" }

            return ToolResult(
                "read \"$shown\": no section \"$section\". Its headings: $headings.",
                notes = listOf(shown)
            )
        }

        val whole = part.textIn(text)

        val more = if (whole.length > SECTION_CHARS) {
            "\n(Its first $SECTION_CHARS of ${whole.length} characters: read one of its subsections for the rest.)"
        } else {
            ""
        }

        return ToolResult(
            "read \"$shown\", section \"${part.heading}\" " +
                "(${TextOutline.wordsIn(whole)} words):\n" +
                "${CalloutText.plain(whole.take(SECTION_CHARS))}$more",
            notes = listOf(shown)
        )
    }

    companion object {
        const val NAME = "read"
        const val NOTE = "note"
        const val SECTION = "section"
        private const val SECTION_CHARS = 6_000
        private const val NO_TEXT = "nothing found: this note holds no text to work from."
        private const val NOTE_CHARS = 2_500

        private const val TOPIC =
            "\n(Also about this, by its links or tags: notes you have not read, with only their lines that write the " +
                "task's words. Read one for the rest."
    }
}
