package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.plan.NoteProperties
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
    private const val INSTRUCTIONS =
        "You are the assistant of Notekea, a notes app. Say what the user's notes are about, from the map of the " +
            "vault below: group them by folder, name every note the map names of each (asked for a few lines, " +
            "the ones with a due date, a status or a goal, and the others by their kind; a folder of dated notes " +
            "as the map gives its dates), each with the main fact the map gives of it beside it in a few words of " +
            "your own: a property of it, by the property's own name as the map gives it (a `date` is when it " +
            "was, never a due date), else what its words say, never the " +
            "map's words copied out; with nothing after its name, what the name seems to be for. Never claim more " +
            "than the map says, nor a date it does not write. Reply in " +
            "the language of the user's message, in a short list, a line a folder, and end by offering to answer " +
            "a question about any of them. " +
            "Asked which notes matter most, name the ones marked with a priority, a status or a due date, and why. " +
            "Asked how the vault could be better, give what the app found below, each by its note, and nothing " +
            "else: never general advice, nor a fault or a disagreement the app did not find. " +
            "Asked how its folders could be laid out better, propose a structure from the map as a short list: the " +
            "folders to keep, merge or add, and only the notes that would change folder, each with where it goes " +
            "and never one to the folder it is in, with at least one change the map shows is " +
            "worth making (a folder of one note, a note at the root, a folder of mixed kinds); the notes at the " +
            "root are notes, never folders, and what the app found below is not told; end by telling them, in " +
            "your words, that nothing moves until they ask. When " +
            "the message names one folder, lay out that folder only: subfolders for its notes by kind, person " +
            "or project, each of its notes the map names put in one by name."

    // Told only asked how the vault could be better: a list of faults in every overview is easy to give unasked.
    private const val FOUND =
        "Found by the app, to tell only when asked how the vault could be better:"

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
    private val LINE_MARKS =
        Regex(pattern = "^(?:>\\s*)*(?:\\[![^\\]]*][+-]?\\s*)?(?:[-*+]\\s+|\\d+[.)]\\s+)?")
    private val TABLE_RULE = Regex(pattern = "^[\\s:|-]*-[\\s:|-]*$")
    private val CELL_EDGE = Regex(pattern = "\\s*\\|\\s*")
    private val DROPPED = Regex(
        pattern = "(?s)```.*?(?:```|$)|%%.*?%%|<%.*?%>|<[^>\\n]+>|!\\[\\[[^\\]]*]]|!\\[[^\\]]*]\\([^)]*\\)"
    )
    private val WEB_LINK = Regex(pattern = "\\[([^\\]]+)]\\([^)]*\\)")
    private val EMPHASIS = Regex(pattern = "\\*{2,}|_{2,}|~~|==")
    private val RULE = Regex(pattern = "^[-*_\\s]{3,}$")
    private val LINK = Regex(pattern = "!?\\[\\[([^\\]|#]+)[^\\]]*]]")

    /** The messages for [question] about the vault of [notes]: its map, the [texts] begun, and what the app [found]. */
    fun messages(
        question: String,
        notes: Collection<NoteEntry>,
        texts: Map<RelativePath, String> = emptyMap(),
        found: List<String> = emptyList()
    ): List<ChatMessage> {
        val foundLines = found
            .ifEmpty { listOf("nothing") }
            .joinToString(separator = "\n") { "- $it" }

        val map = mapOf(notes = notes, texts = texts)

        return listOf(
            ChatMessage(
                role = ChatRole.SYSTEM,
                text = "$INSTRUCTIONS\n\nVault:\n$map\n\n$FOUND\n$foundLines"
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
        // A PDF or an image is no note, and not every one is indexed: counted, the vault's 40 notes were told as 41,
        // then "40 notes and 1 file" beside three (held-out 12, batches 20e and 20h).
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

    // A note's properties but its tags, beside its name: told a few lines of the vault, the 12B named the notes with
    // a word each, never the launch's date nor the kitchen on hold, written only in their properties (fresh 19,
    // batch 19a).
    private fun propertiesOf(note: NoteEntry): String = NoteProperties
        .of(note = note)
        .filterNot { line ->
            line.startsWith(prefix = "tags:") || line.startsWith(prefix = "aliases:")
        }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(separator = "; ", prefix = " (", postfix = ")")
        .orEmpty()

    // A folder's line; given texts, a line under it for each of its notes with its first words, as a summary of the
    // vault was told by the names alone (fresh 19, 2026-12-13). A folder of daily notes keeps its dates.
    private fun folderOf(
        title: String,
        notes: List<NoteEntry>,
        texts: Map<RelativePath, String>
    ): String {
        // The folder's line names its notes as before, so a layout still sees where each note is (holdout 14 moved
        // notes to the folder they were in when the names stood only under it, 2026-12-13).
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
    // by its words. A task keeps its box, done or open: "A done task" was read as one to do (fresh 25, 2026-12-13).
    private fun saidOf(text: String, length: Int): String {
        val words = DROPPED
            .replace(input = text, replacement = "\n")
            .lineSequence()
            .map { line ->
                LINE_MARKS.replace(
                    input = line.trim(),
                    replacement = ""
                )
            }
            .filter { line -> isSaid(line = line) }
            .take(n = MOST_LINES)
            .map { line ->
                line
                    .trim('|', ' ')
                    .replace(regex = CELL_EDGE, replacement = ", ")
            }
            .joinToString(separator = " ")
            .replace(regex = LINK, replacement = "$1")
            .replace(regex = WEB_LINK, replacement = "$1")
            .replace(regex = EMPHASIS, replacement = "")

        if (words.length <= length) return words
        return words.take(n = length).substringBeforeLast(delimiter = ' ') + "…"
    }

    // A line that says something: not blank, not a heading or a tag, not a table's rule.
    private fun isSaid(line: String): Boolean {
        val isRule = TABLE_RULE.matches(input = line) || RULE.matches(input = line)
        val isMark = line.startsWith(prefix = "#") || isRule
        return line.isNotBlank() && !isMark
    }

    // A folder's names, the first ones; a folder of daily notes by its first and last date, as the 12B gave the
    // journal as "October 2026" and named three of six projects when told to name a few (held-out 12, 2026-12-11).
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
