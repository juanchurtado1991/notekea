package app.notekea.chat.domain.frame

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The notes a task may be about, with the entries in them its words touch (`docs/agent-frame.md`): found by the code
 * from the memory, the open note, names, the search, and every namesake; the model only says which it means.
 */
internal object FrameCandidates {
    /**
     * A note shown to the frame's model: its path, its first line, the entries the task's words touch, the [lines]
     * that write one of them, and what tells it from a note of the same name: the [words] it writes and its [title].
     */
    data class Candidate(
        val path: RelativePath,
        val gist: String,
        val entries: List<String>,
        val lines: List<String> = emptyList(),
        val words: Set<String> = emptySet(),
        val title: String = "",
        // The keys of its frontmatter, folded: a change the task names by one ("set the status") is the note's.
        val properties: Set<String> = emptySet(),
        // The heading of the section each of its [entries] is in: "## Pendientes de envío" says each is pending.
        val headings: Map<String, String> = emptyMap(),
        // The open note, or one the chat's last answer worked on: what "that note" means when no name is said.
        val isTalkedAbout: Boolean = false
    )

    /**
     * The candidates of [paths], from their [texts] (the notes' bodies) and the [keys] of their frontmatter, which
     * the index holds: a body has no frontmatter left to read them from.
     */
    fun of(
        task: String,
        paths: List<RelativePath>,
        texts: Map<RelativePath, String>,
        keys: Map<RelativePath, List<String>> = emptyMap()
    ): List<Candidate> = paths.map { path ->
        val text = texts[path].orEmpty()
        val entries = NoteEntries.of(text = text)

        Candidate(
            path = path,
            gist = gistOf(text = text),
            entries = entriesOf(task = task, entries = entries),
            lines = linesOf(task = task, text = text),
            words = FrameWords.of(text = text) + FrameWords.shortOf(text = text),
            title = text.lineSequence().firstOrNull(::isTitle).orEmpty(),
            properties = keys[path].orEmpty().flatMapTo(destination = mutableSetOf()) {
                FrameWords.of(text = it) + FrameWords.shortOf(text = it)
            },
            headings = entries.associate {
                it.shown to it.heading
            }
        )
    }

    /** How [candidate] is offered to choose: its path, with its title when that says what its name does not. */
    fun optionOf(candidate: Candidate): String {
        val path = candidate.path.bare()

        val title = candidate.title.removePrefix(prefix = "# ").trim()

        val named = FrameWords.of(text = candidate.path.nameWithoutExtension)

        // Personal/Mantenimiento and Taller/Mantenimiento tell no one which is the van's.
        val says = FrameWords.of(text = title).any { word ->
            named.none { FrameWords.isSame(one = it, other = word) }
        }

        return if (says) "$path ($title)" else path
    }

    // The lines of [text] that write a word of [task], headings left out: what tells a note apart from its namesake.
    private fun linesOf(task: String, text: String): List<String> {
        val words = FrameWords.of(text = task)

        return text
            .lineSequence()
            .map { it.trim() }
            .filter {
                it.isNotEmpty() &&
                    !it.startsWith(prefix = "#") &&
                    touches(line = it, words = words)
            }
            .map { it.take(n = ENTRY) }
            .take(n = MOST_LINES)
            .toList()
    }

    /** The paths shown, at most [MOST]: [first] (the memory's, the open note), named, found, then their namesakes. */
    fun pathsOf(
        task: String,
        notes: Collection<NoteEntry>,
        found: List<RelativePath>,
        first: List<RelativePath>
    ): List<RelativePath> {
        val words = FrameWords.of(text = task)

        val markdown = notes
            .map { it.file.path }
            .filter { it.isMarkdown }
            .toSet()

        val named = markdown.filter { path ->
            val title = path.bare()

            FrameWords.of(text = title).any { word ->
                words.any { FrameWords.isSame(one = it, other = word) }
            }
        }

        // The notes a name the task writes names come first: in "add to Callum's note … office hours", note and
        // hours name a dozen notes, and neither Callum is cut.
        val names = FrameWords
            .namesOf(text = task)
            .filter { name ->
                name.any { it.isLetter() }
            }

        val (byName, byWord) = named.partition { path ->
            FrameWords.of(text = path.nameWithoutExtension).any { word ->
                names.any { FrameWords.isSame(one = it, other = word) }
            }
        }

        val picked = (first + byName + byWord + found)
            .filter {
                it in markdown
            }
            .distinct()
            .take(n = MOST)

        val namesakes = picked.flatMap { path ->
            markdown.filter {
                val isNamesake = it.nameWithoutExtension.equals(
                    other = path.nameWithoutExtension,
                    ignoreCase = true
                )

                it != path && isNamesake
            }
        }

        // The namesakes come after the notes picked, past their limit: the choice between them is the one the frame
        // must see.
        return (picked + namesakes).distinct().take(n = MOST + NAMESAKES)
    }

    // A heading of the first level at a line's start: the note's title.
    private fun isTitle(line: String): Boolean = LineMarks.of(line = line).run {
        headingLevel == 1 && blockStart == 0
    }

    // The first line of what the note says: past its properties, not a heading, a line of tags or a rule.
    private fun gistOf(text: String): String = NoteDocument
        .fromText(text = text)
        .body
        .lineSequence()
        .map { it.trim() }
        .firstOrNull {
            it.isNotEmpty() &&
                !it.startsWith(prefix = MarkdownSyntax.HEADING_MARK) &&
                !MarkdownSyntax.RULE_LINE.matches(input = it)
        }
        .orEmpty()
        .take(n = GIST)

    /**
     * The [entries] of a note, its lists, task lists and tables, that the task's words touch: by a word of their own,
     * or by the heading of the section they are in ("## Appointments" holds the appointments whatever they say); every
     * entry when fewer than two are touched.
     */
    fun entriesOf(task: String, entries: List<NoteEntries.Entry>): List<String> {
        val words = FrameWords.of(text = task)
        if (words.isEmpty()) return emptyList()

        // An entry that writes a code of the task, letters with digits, is touched first: "change B-05 severity to
        // high" shows B-05 before B-01 and B-07, which write high.
        val codes = FrameWords
            .codesOf(text = task)
            .filter { code ->
                code.any { it.isLetter() }
            }

        val coded = entries.filter { entry ->
            FrameWords.codesOf(text = entry.line).any {
                it in codes
            }
        }

        val touched = coded + entries.filter {
            it !in coded && (touches(it.line, words) || touches(it.heading, words))
        }

        // Fewer than two touched: every entry, for the model to mark. "My physio appointment" touches the one
        // entry that says physio, and the other sessions of the note are asked about too.
        // The one touched goes first when the note has more than are shown: "B-05" of twenty rows is never cut.
        val every = if (entries.size > MOST_ENTRIES) touched + entries else entries

        return touched
            .takeIf { it.size > 1 }
            .orEmpty()
            .ifEmpty { every }
            .map { it.shown }
            .distinct()
            .take(n = MOST_ENTRIES)
    }

    /** The entries of [text] that write one of [words]. */
    fun touchedOf(words: Set<String>, text: String): List<String> = NoteEntries
        .of(text = text)
        .filter { touches(it.line, words) }
        .map { it.shown }
        .distinct()
        .take(n = MOST_ENTRIES)

    private fun touches(
        line: String,
        words: Set<String>
    ): Boolean = FrameWords.of(text = line).any { word ->
        words.any { FrameWords.isSame(one = it, other = word) }
    }

    private const val MOST = 10
    private const val NAMESAKES = 4
    private const val MOST_ENTRIES = 12
    private const val MOST_LINES = 3
    private const val GIST = 120
    private const val ENTRY = 140
}
