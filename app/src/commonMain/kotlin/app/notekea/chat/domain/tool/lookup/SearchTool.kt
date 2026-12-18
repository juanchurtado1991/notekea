package app.notekea.chat.domain.tool.lookup

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.plan.NoteProperties
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolArgument
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolEffect
import app.notekea.chat.domain.tool.ToolResult
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.PluralForms
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * The passages of the notes that match some words, the notes whose properties hold one of them, and, with a
 * [noteTextCache], every note whose text writes them all: "tag the journal notes that mention the garden".
 */
class SearchTool(
    private val passageSearch: PassageSearch,
    private val noteTextCache: NoteTextCache? = null
) : ChatTool {
    override val name = NAME
    override val description =
        "words to look for in the notes; you get the passages that match and every note that writes them."
    override val arguments = listOf(ToolArgument(name = QUERY))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.text(name = QUERY)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val query = call.text(name = QUERY)

        val passages = passageSearch
            .excerpts(context.vaultPath, context.looked, query, count = FOUND)
            .valueOrNull()
            .orEmpty()

        val before = context.searched.getOrPut(key = query.trim().lowercase()) { mutableListOf() }
        val shown = unshown(passages = passages, before = before).take(n = PASSAGES)
        before += shown.filterNot { isIn(passage = it, passages = before) }
        context.passages += shown.filterNot { isIn(passage = it, passages = context.passages) }

        val lines = named(query = query, context = context) + shown.map {
            "- ${it.note.nameWithoutExtension}: ${it.text.take(n = PASSAGE_CHARS).replace('\n', ' ')}"
        } + propertiesMatching(query = query, context = context) + writing(
            query = query,
            context = context
        )

        if (lines.isEmpty()) return ToolResult(forModel = "search \"$query\": nothing found.")

        return ToolResult(forModel = "search \"$query\":\n" + lines.joinToString(separator = "\n"))
    }

    // A search the turn already ran shows the next best passages, not the same ones again: the 12B searched
    // "octubre" four times for the October meetings, was shown the same four each time, and its summary left out the
    // fifth meeting (held-out 11, 2026-12-17). Every passage shown before, they are shown again: the model is told
    // what the notes hold, never that nothing was found. Only the same words: a search in other words is another
    // question, and its best passages answer it though an earlier search showed them (run qual2).
    private fun unshown(
        passages: List<AnswerSource>,
        before: List<AnswerSource>
    ): List<AnswerSource> = passages
        .filterNot { isIn(passage = it, passages = before) }
        .ifEmpty { passages }

    private fun isIn(passage: AnswerSource, passages: List<AnswerSource>): Boolean = passages.any {
        val isSame = it.note == passage.note && it.range == passage.range
        isSame
    }

    // The passages are the best few: a task about every note that mentions a word needs them all, by name (the
    // loop's fifth run tagged all six journal notes for "the ones that mention the garden" from four passages).
    private suspend fun writing(query: String, context: ToolContext): List<String> {
        val cache = noteTextCache ?: return emptyList()
        val words = wordsOf(text = query)
        if (words.isEmpty()) return emptyList()

        val bodies = cache
            .textsOf(context.vaultPath, context.looked.filter { it.file.path.isMarkdown })
            .mapValues { (_, text) -> TextFolder.fold(text = text.body) }

        val written = words.map { writtenAs(word = it, bodies = bodies.values) }

        val names = bodies
            .filterValues { body ->
                written.all { it.containsMatchIn(input = body) }
            }
            .keys
            .map { it.bare() }
            .sorted()

        if (names.isEmpty()) return emptyList()

        val shown = names.take(n = WRITING_NOTES).joinToString()

        val more = (names.size - WRITING_NOTES)
            .takeIf { it > 0 }
            ?.let { ", and $it more" }
            .orEmpty()

        val said = words.joinToString(separator = " ")

        return listOf("Every note that writes \"$said\" (${names.size}): $shown$more")
    }

    // The notes and charts whose name writes every word of the query: "Study Cards" found a contract's passage, and
    // the 12B linked the contract, not the chart "Ecosistema Qwen y Study Cards" (the developer's thumbs, 2026-12-10).
    private fun named(query: String, context: ToolContext): List<String> {
        val words = wordsOf(text = query)
        if (words.isEmpty()) return emptyList()

        val paths = context.looked.map { it.file.path } + context.charts

        val names = paths.distinct().filter { path ->
            val name = TextFolder.fold(text = path.nameWithoutExtension)
            words.all { wholeWord(word = it).containsMatchIn(input = name) }
        }

        if (names.isEmpty()) return emptyList()

        val said = names.take(n = WRITING_NOTES).joinToString { path ->
            if (path.isChart) {
                "${path.value.substringBeforeLast(delimiter = '.')} (a chart)"
            } else {
                path.bare()
            }
        }

        return listOf("Named so: $said")
    }

    // A word as a folded text writes it, whole, in its singular or its plural: "invoice" is written by "invoices" and
    // "cafe" by "Café", "cat" is not by "category". A note's text is searched as it is, not split into its words.
    // Of a plural's two singulars, the one the notes write: "notes" is "note" where the notes write "note", not
    // "not"; "reuniones" is "reunion", as no note writes "reunione" (the code review of 2026-12-03).
    private fun writtenAs(word: String, bodies: Collection<String>): Regex {
        val bare = word.removeSuffix(suffix = "s")
        val stem = word.removeSuffix(suffix = "es")
        val isBare = wholeWord(word = bare)

        val isBareWritten = bare != word &&
            bodies.any { isBare.containsMatchIn(input = it) }

        val forms = PluralForms
            .of(word = word, shortest = MIN_WORD)
            .filterNot { form ->
                isBareWritten &&
                    form == stem &&
                    form != bare
            }
            .joinToString(separator = "|") { Regex.escape(literal = it) }

        return Regex(pattern = "(?<![\\p{L}\\p{N}])(?:$forms)(?:s|es)?(?![\\p{L}\\p{N}])")
    }

    private fun wholeWord(word: String): Regex =
        Regex(pattern = "(?<![\\p{L}\\p{N}])${Regex.escape(literal = word)}(?![\\p{L}\\p{N}])")

    // The words of a text, folded. The code review of 2026-11-22: split at spaces, commas, stops and "?" only, a
    // word kept its quotes, its brackets or its "¿".
    private fun wordsOf(text: String): Set<String> = TextFolder
        .fold(text = text)
        .split(regex = NOT_WORD)
        .filter { it.length >= MIN_WORD }
        .toSet()

    // The index reads a note's text, not its frontmatter: notes whose property values hold a word of the query.
    private fun propertiesMatching(query: String, context: ToolContext): List<String> {
        val words = wordsOf(text = query)

        return context
            .looked
            .filter { note ->
                val properties = NoteProperties.of(note = note).joinToString(separator = "\n")
                val values = wordsOf(text = properties)

                words.any {
                    it in values
                }
            }
            .take(n = PROPERTY_NOTES)
            .map { note ->
                val written = NoteProperties.of(note = note).joinToString(separator = "; ")
                "- ${note.file.path.nameWithoutExtension} (properties: $written)"
            }
    }

    companion object {
        const val NAME = "search"
        const val QUERY = "query"
        private const val PASSAGES = 4

        // Four searches' passages: a search run again has the next best to show.
        private const val FOUND = PASSAGES * 4
        private const val MIN_WORD = 3
        private const val PROPERTY_NOTES = 8
        private const val PASSAGE_CHARS = 400
        private const val WRITING_NOTES = 40
        private val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}]+")
    }
}
