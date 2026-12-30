package app.notekea.feature.chat.domain.prompt

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownCode
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.markdown.TableRow
import app.notekea.core.common.markdown.WebAddress
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.feature.chat.domain.writing.NoteProperties

object OverviewPrompt {
    private const val ASSISTANT = "You are the assistant of Notekea, a notes app."
    private const val LANGUAGE = "Reply in the language of the user's message."
    private const val FOUND = "Found by the app:"

    const val MOST_SAID = 60

    private const val NAMES_PER_FOLDER = 8
    private const val SAID_LENGTH = 120
    private const val SHORTEST_SAID = 40
    private const val SAID_IN_ALL = 3600
    private const val MOST_LINES = 12
    private const val MAX_FOLDERS = 25
    private const val MAX_TAGS = 15

    private const val PRIORITY = "priority"
    private val MARKS = setOf(PRIORITY, KnownProperty.STATUS.key, KnownProperty.DUE.key)

    private val DROPPED = Regex(
        "${MarkdownPatterns.COMMENT.pattern}|<%.*?%>|<[^>\\n]+>|" +
            "${MarkdownPatterns.WIKI_EMBED.pattern}|" +
            MarkdownPatterns.MARKDOWN_EMBED.pattern
    )
    private val EMPHASIS = InlineMarks.dropped()

    fun messages(
        question: String,
        kinds: List<OverviewKind>,
        notes: Collection<NoteEntry>,
        texts: Map<RelativePath, String> = emptyMap(),
        found: List<String> = emptyList()
    ): List<ChatMessage> {
        val map = if (kinds.any { it != OverviewKind.BETTER }) {
            "Vault:\n${mapOf(notes, texts)}"
        } else {
            null
        }

        val mended = if (OverviewKind.BETTER in kinds) {
            found
                .ifEmpty { listOf("nothing") }
                .joinToString("\n", "$FOUND\n") { "- $it" }
        } else {
            null
        }

        val given = listOfNotNull(map, mended).joinToString("\n\n")
        val instructions = kinds.joinToString("\n\n") { it.instructions }

        return listOf(
            ChatMessage(ChatRole.SYSTEM, "$ASSISTANT $instructions $LANGUAGE\n\n$given"),
            ChatMessage(ChatRole.USER, question)
        )
    }

    /** Daily-note folders are left out, as their dates say enough. */
    fun saidNotes(notes: Collection<NoteEntry>): List<NoteEntry> = notes
        .groupBy { it.file.path.parent }
        .values
        .filterNot { isDated(it) }
        .flatten()

    fun mapOf(notes: Collection<NoteEntry>, texts: Map<RelativePath, String> = emptyMap()): String {
        // PDFs and images are left out of the count: they are no notes.
        val written = notes.filter {
            it.file.path.isMarkdown || it.file.path.isChart
        }

        return mapOfWritten(written, texts)
    }

    private fun mapOfWritten(notes: List<NoteEntry>, texts: Map<RelativePath, String>): String {
        val byFolder = notes.groupBy {
            it.file.path.parent
                ?.takeUnless { folder -> folder.isRoot }
                ?.value
        }

        val folders = byFolder
            .filterKeys { it != null }
            .entries
            .sortedByDescending { it.value.size }
            .take(n = MAX_FOLDERS)
            .map { (folder, inIt) -> folderOf("$folder", inIt, texts) }

        val root = byFolder[null]?.let {
            folderOf("At the root", it, texts)
        }

        val tags = notes
            .flatMap { it.allTags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(n = MAX_TAGS)
            .joinToString { "#${it.key}" }
            .takeIf { it.isNotEmpty() }
            ?.let { "Tags: $it" }

        val marked = notes
            .mapNotNull { note ->
                val keys = note.metadata.properties.filter {
                    it.key.lowercase() in MARKS
                }

                if (keys.isEmpty()) return@mapNotNull null

                val said = NoteProperties.of(note = note).filter { line ->
                    keys.any { line.startsWith("${it.key}:") }
                }

                "${note.file.path.nameWithoutExtension} (${said.joinToString()})"
            }.take(n = NAMES_PER_FOLDER)
            .joinToString(separator = "; ")
            .takeIf { it.isNotEmpty() }
            ?.let { "Marked: $it" }

        val lines = listOf("${notes.size} notes.") + folders + listOfNotNull(root, tags, marked)

        return lines.joinToString("\n")
    }

    private fun propertiesOf(note: NoteEntry): String = NoteProperties
        .of(note = note)
        .filterNot { line ->
            line.startsWith("tags:") || line.startsWith("aliases:")
        }.sortedByDescending { it.startsWith("${KnownProperty.DUE.key}:", true) }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(separator = "; ", prefix = " (", postfix = ")")
        .orEmpty()

    private fun folderOf(
        title: String,
        notes: List<NoteEntry>,
        texts: Map<RelativePath, String>
    ): String {
        val folder = "- $title (${notes.size}): ${namesOf(notes)}"
        val isNamed = texts.isEmpty() || isDated(notes)
        if (isNamed) return folder

        val length = (SAID_IN_ALL / texts.size).coerceIn(SHORTEST_SAID, SAID_LENGTH)

        val said = notes
            .sortedBy { it.file.path.nameWithoutExtension }
            .map { note ->
                val name = note.file.path.nameWithoutExtension
                val text = texts[note.file.path].orEmpty()
                val words = saidOf(text, length)
                val named = name + propertiesOf(note)
                if (words.isEmpty()) "  - $named" else "  - $named: $words"
            }

        return (listOf(folder) + said).joinToString("\n")
    }

    private fun saidOf(text: String, length: Int): String {
        val prose = MarkdownCode.linesOutsideFences(text).joinToString("\n")

        val linked = WebAddress.BRACKETED_ANY.replace(prose, "$1")

        val words = DROPPED
            .replace(input = linked, replacement = "\n")
            .lineSequence()
            .map(::unmarked)
            .filter { line -> isSaid(line) }
            .take(n = MOST_LINES)
            .map { line -> TableRow.cellsJoined(line, ", ") }
            .joinToString(separator = " ")
            .let(MarkdownPatterns::withLinksShown)
            .replace(EMPHASIS, "")

        if (words.length <= length) return words
        return words.take(n = length).substringBeforeLast(delimiter = ' ') + "…"
    }

    private fun unmarked(line: String): String {
        val marks = LineMarks.of(line)
        val start = if (marks.isListItem) marks.boxStart else marks.blockStart
        return line.substring(start).trim()
    }

    private fun isSaid(line: String): Boolean {
        val isRule = TableRow.isDelimiterRow(line) || MarkdownSyntax.RULE_LINE.matches(line)

        val isMark = LineMarks.of(line).isHeadingOrTag || isRule
        return line.isNotBlank() && !isMark
    }

    private fun namesOf(notes: List<NoteEntry>): String {
        val names = notes.map { it.file.path.nameWithoutExtension }.sorted()
        if (isDated(notes)) return "dated ${names.first()} to ${names.last()}"
        val more = names.size - NAMES_PER_FOLDER
        val rest = if (more > 0) " and $more more" else ""
        return names.take(n = NAMES_PER_FOLDER).joinToString() + rest
    }

    private fun isDated(notes: List<NoteEntry>): Boolean =
        notes.size > 1 && notes.all { CalendarDate.ISO_DAY.matches(it.file.path.nameWithoutExtension) }
}
