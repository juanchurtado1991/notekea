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
        val entries: List<FrameEntry>,
        val lines: List<String> = emptyList(),
        val title: String = "",
        // The open note, or one the chat's last answer worked on: what "that note" means when no name is said.
        val isTalkedAbout: Boolean = false,
        // Whether it is among the few the model is shown; the code looks at every note the task names.
        val isShown: Boolean = true,
        // Every line of its text, past its properties: where an entry chosen before is now.
        val body: List<String> = emptyList()
    )

    /** The candidates of [paths], from their [texts]. */
    fun of(
        task: String,
        paths: List<RelativePath>,
        texts: Map<RelativePath, String>
    ): List<Candidate> = paths.map { path ->
        val text = texts[path].orEmpty()

        Candidate(
            path,
            gistOf(text),
            NoteEntries.of(text).distinct(),
            linesOf(task, text),
            text.lineSequence().firstOrNull(::isTitle).orEmpty(),
            body = NoteDocument.fromText(text).body.lines()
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

    /** The [notes] whose path writes a word of [task]. */
    fun namedOf(task: String, notes: Collection<NoteEntry>): List<RelativePath> {
        val words = FrameWords.of(task)

        return notes
            .map { it.file.path }
            .filter { path ->
                path.isMarkdown && FrameWords.of(text = path.bare()).any { FrameWords.holds(words, it) }
            }
    }

    /**
     * The paths shown, at most [MOST]: [first] (chosen, the memory's, the open note), then those named, of the day the
     * task tells before the rest, those found, then their namesakes. Those the [request] itself names come before those
     * only what came with it does: an answer to keep that tells a month names every day's note of it, and "add it to
     * the trip note" lost the trip.
     */
    fun pathsOf(
        task: String,
        notes: Collection<NoteEntry>,
        found: List<RelativePath>,
        first: List<RelativePath>,
        today: String? = null,
        request: String = task
    ): List<RelativePath> {
        val markdown = notes
            .map { it.file.path }
            .filter { it.isMarkdown }
            .toSet()

        val named = byNameFirst(request, notes)
        val days = AskedDays(request, today)
        val byDay = named.filter { days.isWrittenIn(it.nameWithoutExtension) }

        val picked = (first + byDay + named + byNameFirst(task, notes) + found)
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

    // The notes named by [text], those a name it writes names first: in "add to Callum's note … office hours", note and
    // hours name a dozen notes, and neither Callum is cut.
    private fun byNameFirst(text: String, notes: Collection<NoteEntry>): List<RelativePath> {
        val names = FrameWords
            .namesOf(text = text)
            .filter { name ->
                name.any { it.isLetter() }
            }

        val (byName, byWord) = namedOf(text, notes).partition { path ->
            FrameWords.of(text = path.nameWithoutExtension).any { FrameWords.holds(names, it) }
        }

        return byName + byWord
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

    private fun touches(
        line: String,
        words: Set<String>
    ): Boolean = FrameWords.of(text = line).any { FrameWords.holds(words, it) }

    private const val MOST = 10
    private const val NAMESAKES = 4
    private const val MOST_LINES = 3
    private const val GIST = 120
    private const val ENTRY = 140
}
