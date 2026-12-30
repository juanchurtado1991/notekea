package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.chat.domain.tools.app.DatePhrases

internal object FrameCandidates {
    data class Candidate(
        val path: RelativePath,
        val gist: String,
        val entries: List<FrameEntry>,
        val lines: List<String> = emptyList(),
        val title: String = "",
        val isTalkedAbout: Boolean = false,
        val isShown: Boolean = true,
        val body: List<String> = emptyList()
    )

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

    fun optionOf(candidate: Candidate): String {
        val path = candidate.path.bare()

        val title = LineMarks.of(candidate.title).headingTitle

        val named = FrameWords.of(candidate.path.nameWithoutExtension)

        val says = FrameWords.of(text = title).any { !FrameWords.holds(named, it) }

        return if (says) "$path ($title)" else path
    }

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

    fun namedOf(task: String, notes: Collection<NoteEntry>): List<RelativePath> {
        val words = FrameWords.of(task)

        return notes
            .map { it.file.path }
            .filter { path ->
                path.isMarkdown && FrameWords.of(text = path.bare()).any { FrameWords.holds(words, it) }
            }
    }

    fun pathsOf(
        task: String,
        notes: Collection<NoteEntry>,
        found: List<RelativePath>,
        first: List<RelativePath>,
        today: String? = null,
        request: String = task,
        language: String? = null
    ): List<RelativePath> {
        val markdown = notes
            .map { it.file.path }
            .filter { it.isMarkdown }
            .toSet()

        val named = byNameFirst(request, notes)
        val days = AskedDays(request, DatePhrases.spokenIn(language), today)
        val byDay = named.filter { days.isWrittenIn(it.nameWithoutExtension) }

        val picked = (first + byDay + named + byNameFirst(task, notes) + found)
            .filter {
                it in markdown
            }.distinct()
            .take(MOST)

        val namesakes = picked.flatMap { path ->
            markdown.filter { it != path && FrameWords.isNamesake(it, path) }
        }

        return (picked + namesakes).distinct().take(MOST + NAMESAKES)
    }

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

    private fun isTitle(line: String): Boolean = LineMarks.of(line = line).run {
        headingLevel == 1 && blockStart == 0
    }

    fun gistOf(text: String): String = NoteDocument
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
