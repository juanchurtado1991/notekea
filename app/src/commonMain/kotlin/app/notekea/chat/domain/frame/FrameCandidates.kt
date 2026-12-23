package app.notekea.chat.domain.frame

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The notes a task may be about, with the entries in them: found by the code from the memory, the open
 * note, names, the search, and every namesake; the model only says which it means.
 */
internal object FrameCandidates {
    /**
     * A note shown to the frame's model: its path, its first line, its [entries], the [lines]
     * that write a word of the task, and its [title], which can tell it from a note of the same name.
     */
    data class Candidate(
        val path: RelativePath,
        val gist: String,
        val entries: List<String>,
        val lines: List<String> = emptyList(),
        val title: String = "",
        // The heading of the section each of its [entries] is in: "## Pendientes de envío" says each is pending.
        val headings: Map<String, String> = emptyMap(),
        // The open note, or one the chat's last answer worked on: what "that note" means when no name is said.
        val isTalkedAbout: Boolean = false
    )

    /** The candidates of [paths], from their [texts]. */
    fun of(
        task: String,
        paths: List<RelativePath>,
        texts: Map<RelativePath, String>
    ): List<Candidate> = paths.map { path ->
        val text = texts[path].orEmpty()
        val entries = NoteEntries.of(text)

        Candidate(
            path,
            gistOf(text),
            entries.map { it.shown }.distinct(),
            linesOf(task, text),
            text.lineSequence().firstOrNull(::isTitle).orEmpty(),
            entries.associate {
                it.shown to it.heading
            }
        )
    }

    /** How [candidate] is offered to choose: its path, with its title when that says what its name does not. */
    fun optionOf(candidate: Candidate): String {
        val path = candidate.path.bare()

        val title = LineMarks.of(candidate.title).headingTitle

        val named = FrameWords.of(candidate.path.nameWithoutExtension)

        // Personal/Mantenimiento and Taller/Mantenimiento tell no one which is the van's.
        val says = FrameWords.of(text = title).any { !FrameWords.holds(named, it) }

        return if (says) "$path ($title)" else path
    }

    // The lines of [text] that write a word of [task], headings left out: what tells a note apart from its namesake.
    private fun linesOf(task: String, text: String): List<String> {
        val words = FrameWords.of(task)

        return text
            .lineSequence()
            .map { it.trim() }
            .filter {
                it.isNotEmpty() &&
                    !LineMarks.of(it).isHeadingOrTag &&
                    touches(it, words)
            }.map { it.take(ENTRY) }
            .take(MOST_LINES)
            .toList()
    }

    /** The paths shown, at most [MOST]: [first] (the memory's, the open note), named, found, then their namesakes. */
    fun pathsOf(
        task: String,
        notes: Collection<NoteEntry>,
        found: List<RelativePath>,
        first: List<RelativePath>
    ): List<RelativePath> {
        val words = FrameWords.of(task)

        val markdown = notes
            .map { it.file.path }
            .filter { it.isMarkdown }
            .toSet()

        val named = markdown.filter { path ->
            val title = path.bare()

            FrameWords.of(text = title).any { FrameWords.holds(words, it) }
        }

        // The notes a name the task writes names come first: in "add to Callum's note … office hours", note and
        // hours name a dozen notes, and neither Callum is cut.
        val names = FrameWords
            .namesOf(text = task)
            .filter { name ->
                name.any { it.isLetter() }
            }

        val (byName, byWord) = named.partition { path ->
            FrameWords.of(text = path.nameWithoutExtension).any { FrameWords.holds(names, it) }
        }

        val picked = (first + byName + byWord + found)
            .filter {
                it in markdown
            }.distinct()
            .take(MOST)

        val namesakes = picked.flatMap { path ->
            markdown.filter { it != path && FrameWords.isNamesake(it, path) }
        }

        // The namesakes come after the notes picked, past their limit: the choice between them is the one the frame
        // must see.
        return (picked + namesakes).distinct().take(MOST + NAMESAKES)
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
                !LineMarks.of(it).isHeadingOrTag &&
                !MarkdownSyntax.RULE_LINE.matches(it)
        }.orEmpty()
        .take(GIST)

    /** The entries of [text] that write one of [words]. */
    fun touchedOf(words: Set<String>, text: String): List<String> = NoteEntries
        .of(text = text)
        .filter { touches(it.line, words) }
        .map { it.shown }
        .distinct()
        .take(MOST_ENTRIES)

    private fun touches(
        line: String,
        words: Set<String>
    ): Boolean = FrameWords.of(text = line).any { FrameWords.holds(words, it) }

    private const val MOST = 10
    private const val NAMESAKES = 4
    private const val MOST_ENTRIES = 12
    private const val MOST_LINES = 3
    private const val GIST = 120
    private const val ENTRY = 140
}
