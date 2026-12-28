package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.CutList
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.core.domain.WholeWord
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * Note passages that match some words, notes whose properties hold one, every note whose text writes them all, and
 * apart, those that write a word alike.
 */
class SearchTool(
    private val passageSearch: PassageSearch,
    private val noteTextCache: NoteTextCache
) : ChatTool {
    override val name = NAME
    override val description =
        "words to look for in the notes; you get the passages that match and every note that writes them."
    override val arguments = listOf(ToolArgument(QUERY))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.text(QUERY)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val query = call.text(QUERY)

        val passages = passageSearch
            .excerpts(context.vaultPath, context.looked, query, context.scope != null)
            .valueOrNull()
            .orEmpty()

        val shown = passages.take(PASSAGES)
        context.passages += shown

        val lines = named(query = query, context = context) + shown.map {
            "- ${it.note.nameWithoutExtension}: ${it.text.take(n = PASSAGE_CHARS).replace('\n', ' ')}"
        } + propertiesMatching(query, context) + writing(query, context)

        if (lines.isEmpty()) return ToolResult("search \"$query\": nothing found.", true)

        return ToolResult(
            "search \"$query\":\n" + lines.joinToString("\n"),
            notes = shown.map { it.note.nameWithoutExtension }
        )
    }

    // The passages are the best few: a task about every note that mentions a word needs them all, by name (the
    // loop's fifth run tagged all six journal notes for "the ones that mention the garden" from four passages). A word
    // alike is told apart, for the model to say whether it is the same: what is done to every note that writes "Luis"
    // is not done to Luisa's.
    private suspend fun writing(query: String, context: ToolContext): List<String> {
        val words = wordsOf(query)
        if (words.isEmpty()) return emptyList()

        val bodies = noteTextCache
            .textsOf(context.vaultPath, context.lookedNotes)
            .mapValues { (_, text) -> TextFolder.fold(text.body) }

        val written = WordsWritten(words, bodies)
        val names = written.notes.map { it.bare() }.sorted()
        val said = words.joinToString(" ")

        val every = names.takeIf { it.isNotEmpty() }?.let {
            "Every note that writes \"$said\" (${it.size}): ${CutList.inLine(it, WRITING_NOTES)}"
        }

        return listOfNotNull(every, alikeLine(written.alike, WRITING_NOTES - names.size))
    }

    // As many notes as the line of every note leaves [room] for, so both name no more than one did; the words left out
    // are counted.
    private fun alikeLine(alike: List<Pair<String, List<RelativePath>>>, room: Int): String? {
        if (alike.isEmpty()) return null

        val before = alike.runningFold(0) { sum, (_, notes) -> sum + notes.size }

        val fitting = alike.zip(before).filter { (_, named) -> named < room }

        val shown = fitting.map { (found, named) ->
            val (word, notes) = found
            val names = notes.map { it.bare() }.sorted()
            "\"$word\" (${notes.size}): ${CutList.inLine(names, room - named)}"
        }

        val left = alike.size - shown.size
        val told = if (left > 0) shown + "$left more such words" else shown

        return "Others write a word like it, the same or another: ${told.joinToString("; ")}"
    }

    // The notes and charts whose name writes every word of the query: "Study Cards" is the chart "Ecosistema Qwen y
    // Study Cards", not a contract whose passage writes the words.
    private fun named(query: String, context: ToolContext): List<String> {
        val words = wordsOf(query)
        if (words.isEmpty()) return emptyList()

        val paths = context.looked.map { it.file.path } + context.charts

        val names = paths.distinct().filter { path ->
            val name = TextFolder.fold(path.nameWithoutExtension)
            words.all { WholeWord.of(it).containsMatchIn(name) }
        }

        if (names.isEmpty()) return emptyList()

        val said = names.map { path ->
            if (path.isChart) {
                "${path.value.substringBeforeLast('.')} (a chart)"
            } else {
                path.bare()
            }
        }

        return listOf("Named so: ${CutList.inLine(said, WRITING_NOTES)}")
    }

    // The words of a text, folded, split at every mark: split at spaces, commas, stops and "?" only, a word would
    // keep its quotes, its brackets or its "¿".
    private fun wordsOf(text: String): Set<String> = TextFolder
        .words(
            text,
            MIN_WORD
        ).toSet()

    // The index reads a note's text, not its frontmatter: notes whose properties hold a word of the query. One
    // already among the passages is listed too, as its passage may not say them. They are a few, as the passages are:
    // one word is enough to match, so how many more do is not said, or the model goes and reads notes of other matters.
    private fun propertiesMatching(query: String, context: ToolContext): List<String> {
        val words = wordsOf(query)

        return context
            .looked
            .map { it.file.path.nameWithoutExtension to NoteProperties.of(it) }
            .filter { (_, properties) -> wordsOf(properties.joinToString("\n")).any { it in words } }
            .take(n = PROPERTY_NOTES)
            .map { (name, properties) -> "- $name (properties: ${properties.joinToString("; ")})" }
    }

    companion object {
        const val NAME = "search"
        const val QUERY = "query"
        private const val PASSAGES = 4
        private const val MIN_WORD = 3
        private const val PROPERTY_NOTES = 8
        private const val PASSAGE_CHARS = 400
        private const val WRITING_NOTES = 40
    }
}
