package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.InlineMarks
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * What the model is given to say what the vault holds ("what is in my notes?") or how its folders could be laid out:
 * its folders with how many notes and their names, the notes at its root and its most used tags; given the notes'
 * texts, each note with its first words.
 */
object OverviewPrompt {
    private const val ASSISTANT = "You are the assistant of Notekea, a notes app."
    private const val LANGUAGE = "Reply in the language of the user's message."
    private const val FOUND = "Found by the app:"

    /** The most notes a map gives each note's first words for; a bigger vault is mapped by its names. */
    const val MOST_SAID = 60

    private const val NAMES_PER_FOLDER = 8
    private const val SAID_LENGTH = 120
    private const val SHORTEST_SAID = 40
    private const val SAID_IN_ALL = 3600
    private const val MOST_LINES = 12
    private const val MAX_FOLDERS = 25
    private const val MAX_TAGS = 15
    private val MARKS = setOf("priority", "status", "due")
    private val DATED = Regex(pattern = "\\d{4}-\\d{2}-\\d{2}")
    private val DROPPED = Regex(
        pattern = "${MarkdownPatterns.COMMENT.pattern}|<%.*?%>|<[^>\\n]+>|" +
            "${MarkdownPatterns.WIKI_EMBED.pattern}|" +
            MarkdownPatterns.MARKDOWN_EMBED.pattern
    )
    private val EMPHASIS = InlineMarks.dropped()

    /**
     * The messages for [question], which asks [kinds] of the vault of [notes]: its map, with the [texts] begun, and
     * what the app [found] when asked how it could be better.
     */
    fun messages(
        question: String,
        kinds: List<OverviewKind>,
        notes: Collection<NoteEntry>,
        texts: Map<RelativePath, String> = emptyMap(),
        found: List<String> = emptyList()
    ): List<ChatMessage> {
        val map = if (kinds.any { it != OverviewKind.BETTER }) {
            "Vault:\n${mapOf(notes = notes, texts = texts)}"
        } else {
            null
        }

        val mended = if (OverviewKind.BETTER in kinds) {
            found
                .ifEmpty { listOf("nothing") }
                .joinToString(separator = "\n", prefix = "$FOUND\n") { "- $it" }
        } else {
            null
        }

        val given = listOfNotNull(map, mended).joinToString(separator = "\n\n")
        val instructions = kinds.joinToString(separator = "\n\n") { it.instructions }

        return listOf(
            ChatMessage(
                role = ChatRole.SYSTEM,
                text = "$ASSISTANT $instructions $LANGUAGE\n\n$given"
            ),
            ChatMessage(role = ChatRole.USER, text = question)
        )
    }

    /** The notes a map gives the first words of: all but those of a folder of daily notes, kept by their dates. */
    fun saidNotes(notes: Collection<NoteEntry>): List<NoteEntry> = notes
        .groupBy { it.file.path.parent }
        .values
        .filterNot { isDated(notes = it) }
        .flatten()

    /** The vault as the model reads it: a line per folder, the root's notes, the tags; each note's [texts] begun. */
    fun mapOf(notes: Collection<NoteEntry>, texts: Map<RelativePath, String> = emptyMap()): String {
        // A PDF or an image is no note, and not every one is indexed: counted, they would make the vault's 40 notes
        // 41.
        val written = notes.filter {
            it.file.path.isMarkdown || it.file.path.isChart
        }

        return mapOfWritten(notes = written, texts = texts)
    }

    private fun mapOfWritten(notes: List<NoteEntry>, texts: Map<RelativePath, String>): String {
        val byFolder = notes.groupBy {
            it.file.path.parent?.takeUnless { folder -> folder.isRoot }?.value
        }

        val folders = byFolder
            .filterKeys { it != null }
            .entries
            .sortedByDescending { it.value.size }
            .take(n = MAX_FOLDERS)
            .map { (folder, inIt) -> folderOf(title = "$folder", notes = inIt, texts = texts) }

        val root = byFolder[null]?.let {
            folderOf(title = "At the root", notes = it, texts = texts)
        }

        val tags = notes
            .flatMap {
                it.metadata.tags + it.metadata.textTags
            }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(n = MAX_TAGS)
            .joinToString { "#${it.key}" }
            .takeIf { it.isNotEmpty() }
            ?.let { "Tags: $it" }

        // What marks a note as one that matters: "which are the most important?" found nothing marked "important".
        val marked = notes
            .mapNotNull { note ->
                val keys = note.metadata.properties.filter {
                    it.key.lowercase() in MARKS
                }

                if (keys.isEmpty()) return@mapNotNull null

                val said = NoteProperties.of(note = note).filter { line ->
                    keys.any { line.startsWith(prefix = "${it.key}:") }
                }

                "${note.file.path.nameWithoutExtension} (${said.joinToString()})"
            }
            .take(n = NAMES_PER_FOLDER)
            .joinToString(separator = "; ")
            .takeIf { it.isNotEmpty() }
            ?.let { "Marked: $it" }

        val lines = listOf("${notes.size} notes.") + folders + listOfNotNull(root, tags, marked)

        return lines.joinToString(separator = "\n")
    }

    // A note's properties but its tags, beside its name: what is written only in them (a launch's date, a project on
    // hold) is otherwise never told. When it is due goes first: the model tells the first one, "status: active".
    private fun propertiesOf(note: NoteEntry): String = NoteProperties
        .of(note = note)
        .filterNot { line ->
            line.startsWith(prefix = "tags:") || line.startsWith(prefix = "aliases:")
        }
        .sortedByDescending { it.startsWith(prefix = "due:", ignoreCase = true) }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(separator = "; ", prefix = " (", postfix = ")")
        .orEmpty()

    // A folder's line; given texts, a line under it for each of its notes with its first words, so a summary of the
    // vault is not told by the names alone. A folder of daily notes keeps its dates.
    private fun folderOf(
        title: String,
        notes: List<NoteEntry>,
        texts: Map<RelativePath, String>
    ): String {
        // The folder's line names its notes as before, so a layout still sees where each note is: with the names only
        // under it, notes were moved to the folder they were in.
        val folder = "- $title (${notes.size}): ${namesOf(notes = notes)}"
        val isNamed = texts.isEmpty() || isDated(notes = notes)
        if (isNamed) return folder

        // Each note's words fewer as the notes are more, so the map fits a small model's window.
        val length = (SAID_IN_ALL / texts.size).coerceIn(
            minimumValue = SHORTEST_SAID,
            maximumValue = SAID_LENGTH
        )

        val said = notes
            .sortedBy { it.file.path.nameWithoutExtension }
            .map { note ->
                val name = note.file.path.nameWithoutExtension
                val text = texts[note.file.path].orEmpty()
                val words = saidOf(text = text, length = length)
                val named = name + propertiesOf(note = note)
                if (words.isEmpty()) "  - $named" else "  - $named: $words"
            }

        return (listOf(folder) + said).joinToString(separator = "\n")
    }

    // What a note's text says first, its marks left out: no headings, rules, code, comments, markup or embeds, a link
    // by its words. A task keeps its box, done or open: without it, "A done task" reads as one to do.
    private fun saidOf(text: String, length: Int): String {
        val fences = FenceTracker()

        val prose = text
            .lines()
            .filterNot { fences.read(text = it) }
            .joinToString(separator = "\n")

        // An autolink is its address, as the reading shows it, and no HTML tag dropped.
        val linked = WebAddress.BRACKETED_ANY.replace(input = prose, replacement = "$1")

        val words = DROPPED
            .replace(input = linked, replacement = "\n")
            .lineSequence()
            .map(::unmarked)
            .filter { line -> isSaid(line = line) }
            .take(n = MOST_LINES)
            .map { line -> TableRow.cellsJoined(line = line, separator = ", ") }
            .joinToString(separator = " ")
            .let(MarkdownPatterns::withLinksShown)
            .replace(regex = EMPHASIS, replacement = "")

        if (words.length <= length) return words
        return words.take(n = length).substringBeforeLast(delimiter = ' ') + "…"
    }

    // [line] past its quote marks, a callout's header and a list's marker; a task's box and a heading's marks stay.
    private fun unmarked(line: String): String {
        val marks = LineMarks.of(line = line)
        val start = if (marks.isListItem) marks.boxStart else marks.blockStart
        return line.substring(startIndex = start).trim()
    }

    // A line that says something: not blank, not a heading or a tag, not a table's rule.
    private fun isSaid(line: String): Boolean {
        val isRule =
            TableRow.isDelimiterRow(line = line) || MarkdownSyntax.RULE_LINE.matches(input = line)

        val isMark = LineMarks.of(line = line).isHeadingOrTag || isRule
        return line.isNotBlank() && !isMark
    }

    // A folder's names, the first ones; a folder of daily notes by its first and last date, as a journal told by a
    // few names reads as "October 2026".
    private fun namesOf(notes: List<NoteEntry>): String {
        val names = notes.map { it.file.path.nameWithoutExtension }.sorted()
        if (isDated(notes = notes)) return "dated ${names.first()} to ${names.last()}"
        val more = names.size - NAMES_PER_FOLDER
        val rest = if (more > 0) " and $more more" else ""
        return names.take(n = NAMES_PER_FOLDER).joinToString() + rest
    }

    // A folder of daily notes: two or more, each named by its date.
    private fun isDated(notes: List<NoteEntry>): Boolean =
        notes.size > 1 && notes.all { DATED.matches(input = it.file.path.nameWithoutExtension) }
}
