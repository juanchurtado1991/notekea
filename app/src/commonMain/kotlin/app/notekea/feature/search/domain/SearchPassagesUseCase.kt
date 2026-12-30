package app.notekea.feature.search.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.PassageSnippet
import app.notekea.core.notes.domain.index.SearchHit
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.notes.domain.text.MarkdownLineStripper
import app.notekea.core.notes.domain.text.NoteTextCache

class SearchPassagesUseCase(
    private val textEmbedder: TextEmbedder,
    private val vectorIndex: VectorIndex,
    private val noteTextCache: NoteTextCache,
    private val markdownLineStripper: MarkdownLineStripper,
    private val searchNoteContent: SearchNoteContentUseCase
) {
    suspend operator fun invoke(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        query: String
    ): Outcome<List<PassageResult>, IndexRunError> {
        val (tags, words) = SearchTerms.of(query)

        if (words.isEmpty()) return Outcome.Success(emptyList())
        val text = words.joinToString(WORD_SEPARATOR)

        val vector = textEmbedder.embed(listOf(text)).valueOrNull()?.single()
            ?: return Outcome.Failure(IndexRunError.Model)

        val allowed = allowedNotes(vaultPath, notes, tags)

        val only = allowed.keys.takeIf { tags.isNotEmpty() }

        val hits = vectorIndex
            .search(
                vaultPath,
                text,
                vector,
                CANDIDATES,
                only
            ).valueOrNull()
            ?: return Outcome.Failure(IndexRunError.Index)

        val texts = noteTextCache.textsOf(vaultPath, allowed.values)

        val folded = words.map { TextFolder.fold(it) }.filter { it.isNotEmpty() }

        val results = hits
            .asSequence()
            .filter {
                it.hasWords || it.closeness >= MIN_CLOSENESS
            }.mapNotNull { hit ->
                val note = allowed[hit.note]

                val body = texts[hit.note]?.body?.takeIf { hit.range.last < it.length }

                if (note == null || body == null) {
                    null
                } else {
                    resultOf(note, hit, body, folded)
                }
            }.distinctBy { it.note.file.path }
            .take(SearchNoteContentUseCase.DEFAULT_LIMIT)
            .toList()

        return Outcome.Success(results)
    }

    private suspend fun allowedNotes(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        tags: List<String>
    ): Map<RelativePath, NoteEntry> {
        val tagged = if (tags.isEmpty()) {
            notes
        } else {
            searchNoteContent(
                vaultPath = vaultPath,
                notes = notes,
                query = tags.joinToString(WORD_SEPARATOR),
                limit = notes.size
            ).map { it.note }
        }

        return tagged.associateBy { it.file.path }
    }

    private fun resultOf(
        note: NoteEntry,
        hit: SearchHit,
        body: String,
        words: List<String>
    ): PassageResult? {
        val passage = body.substring(hit.range)

        val lines = LINE
            .findAll(input = passage)
            .map { it.range }
            .toList()
            .ifEmpty {
                return null
            }

        val headings = headingsIn(body, hit.range.first, lines)

        val best = lines
            .filterNot {
                it in headings
            }.maxByOrNull { range ->
                sharedWords(passage.substring(range), words)
            }
            ?: lines.first()

        val heading = lines
            .takeWhile { it.first < best.first }
            .lastOrNull {
                it in headings
            }?.let { LineMarks.of(passage.substring(it)).headingTitle }
            ?: hit.headingPath.lastOrNull()

        val offset = hit.range.first

        val (snippet, ranges) = snippetOf(passage.substring(best), words)

        return PassageResult(
            note,
            snippet,
            ranges,
            offset + best.first..offset + best.last,
            heading?.takeUnless { it == note.file.path.nameWithoutExtension }
        )
    }

    /** A `# comment` in a code block is no heading, so earlier body is read for open fences. */
    private fun headingsIn(body: String, start: Int, lines: List<IntRange>): Set<IntRange> {
        val fences = FenceTracker()
        var lineStart = 0

        while (lineStart < start) {
            val lineEnd = body
                .indexOf(char = StringPatterns.NEW_LINE_CHAR, startIndex = lineStart)
                .takeIf {
                    it in 0 until start
                } ?: start

            fences.read(body, lineStart, lineEnd)

            lineStart = lineEnd + 1
        }

        val headings = mutableSetOf<IntRange>()

        lines.forEach { range ->
            val line = start + range.first..start + range.last

            val isCode = fences.read(
                body,
                line.first,
                line.last + 1
            )

            val isHeading = !isCode && MarkdownSyntax.HEADING.matches(body.substring(line))

            if (isHeading) headings += range
        }

        return headings
    }

    private fun sharedWords(line: String, words: List<String>): Int = TextFolder.fold(text = line).let { folded ->
        words.count {
            foundPart(folded = folded, word = it) != null
        }
    }

    private fun foundPart(folded: String, word: String): String? {
        if (folded.contains(word)) return word

        val shortest = maxOf(MIN_STEM, word.length - MAX_ENDING)

        return (word.length - 1 downTo shortest)
            .map { word.take(it) }
            .firstOrNull { folded.contains(it) }
    }

    private fun snippetOf(line: String, words: List<String>): Pair<String, List<IntRange>> {
        val plain = markdownLineStripper.strip(line, emptyList()).text

        val found = PassageSnippet.of(
            plain,
            words.toSet(),
            TextFolder::fold,
            scores = { sharedWords(it, words) }
        )

        val cut = found.text.drop(found.highlight.first).trimStart()

        val snippet = if (cut.length > MAX_SNIPPET) {
            cut.take(n = MAX_SNIPPET).trimEnd() + ELLIPSIS
        } else {
            cut
        }

        val folded = TextFolder.foldInPlace(snippet)

        val parts = words.mapNotNull { foundPart(folded, it) }

        val ranges = parts.flatMap { SearchTerms.occurrencesOf(folded, it) }

        return snippet to ranges.sortedBy { it.first }
    }

    private companion object {
        const val CANDIDATES = 200

        // With the bundled model, related passages reach 0.83 closeness and unrelated ones stay at 0.80.
        const val MIN_CLOSENESS = 0.82f
        const val MAX_SNIPPET = 140

        const val MAX_ENDING = 3
        const val MIN_STEM = 4
        const val ELLIPSIS = "…"
        const val WORD_SEPARATOR = " "
        val LINE = Regex(".+")
    }
}
