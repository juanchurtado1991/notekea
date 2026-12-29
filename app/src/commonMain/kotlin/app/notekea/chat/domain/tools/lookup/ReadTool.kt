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

        val with = attachedOf(read)
        val start = CalloutText.plain(read.text.take(NOTE_CHARS))
        val more = moreOf(read.text, context.task.text)
        val also = topicOf(note, read.text, context)
        val apart = TicksApart.of(note, context)

        return ToolResult(
            "read \"$shown\" ($words words$with):\n$properties" +
                "$start$more$unread$apart$also",
            notes = named,
            beside = also
        )
    }

    private fun attachedOf(read: ReadNote): String = read
        .attached
        .takeIf { it.isNotEmpty() }
        ?.let { ", with its attached ${it.joinToString { path -> path.name }}" }
        .orEmpty()

    // What follows the start of a long note: how much was left out, and its parts closest to the [task].
    private fun moreOf(text: String, task: String): String {
        if (text.length <= NOTE_CHARS) return ""

        return "\n(Its first $NOTE_CHARS of ${text.length} characters. A write_note step that names " +
            "this note reads all of it.)" +
            LongNote.restOf(text, task, NOTE_CHARS)
    }

    // What the notes on the same topic say in the task's words (`docs/agent-loop.md`, "Figures and topics"): a note's
    // name alone is no reason to read it.
    private suspend fun topicOf(note: NoteEntry, text: String, context: ToolContext): String {
        val topic = TopicNotes.of(note, text, context, noteTextCache)
        if (topic.isEmpty()) return ""

        context.reads.relate(topic.keys)

        return topic.values.joinToString(PARAGRAPH, TOPIC)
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
            "\n\n(Also about this, by its links or tags: notes you have not read, with only their lines that write " +
                "the task's words. Read one for the rest.)\n\n"
        private const val PARAGRAPH = "\n\n"
    }
}
