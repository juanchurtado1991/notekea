package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.reading.NoteOpener
import app.notekea.feature.chat.domain.tools.reading.TextOutline
import app.notekea.feature.chat.domain.writing.NoteProperties
import app.notekea.feature.chat.domain.writing.ReadNote

class ReadTool(private val noteTextCache: NoteTextCache) : ChatTool {
    private val opener = NoteOpener(noteTextCache)

    override val name = NAME

    override val description =
        "a note's name; you get its text, with the text of the documents attached to it (a pasted PDF). " +
            "Leave section out to read it whole; with a heading of its outline, only that part of a long note."

    override val arguments = listOf(ToolArgument(NOTE), ToolArgument(SECTION, false))

    override val effect = ToolEffect.READS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String {
        val section = call
            .text(name = SECTION)
            .takeIf { it.isNotEmpty() }
            ?.let { " › $it" }
            .orEmpty()

        return context.shownName(call.text(NOTE)) + section
    }

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val name = call.text(NOTE)

        val (note, shown, read) = opener.open(name, context)
            ?: return ToolResult("read \"$name\": ${context.unseenOf(name)}")

        val unread = unreadOf(read)

        val named = listOf(shown)

        if (read.text.isBlank()) {
            return ToolResult("read \"$shown\": $NO_TEXT$unread", true, notes = named)
        }

        val section = call.text(SECTION)

        // A short note is read whole even when a section is asked, or the rest would be hidden.
        val isSection = section.isNotEmpty() && read.text.length > NOTE_CHARS

        if (isSection) {
            return sectionOf(read.text, section, shown) { context.reads.give(note.file.path, it) }
        }

        val properties = NoteProperties.linesOf(note)

        val words = TextOutline.wordsIn(read.text)

        val with = attachedOf(read)
        val start = CalloutText.plain(read.text.take(NOTE_CHARS))
        val more = moreOf(read.text, context.task.text) { context.reads.give(note.file.path, it) }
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

    private fun moreOf(text: String, task: String, onGiven: (IntRange) -> Unit): String {
        onGiven(0 until NOTE_CHARS)
        if (text.length <= NOTE_CHARS) return ""

        val rest = LongNote.restOf(text, task, NOTE_CHARS)
        rest.given.forEach(onGiven)

        return "\n(Its first $NOTE_CHARS of ${text.length} characters. A write_note step that names " +
            "this note reads all of it.)" +
            rest.said
    }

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

    private fun sectionOf(
        text: String,
        section: String,
        shown: String,
        onGiven: (IntRange) -> Unit
    ): ToolResult {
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
        onGiven(part.start until part.start + minOf(whole.length, SECTION_CHARS))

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
