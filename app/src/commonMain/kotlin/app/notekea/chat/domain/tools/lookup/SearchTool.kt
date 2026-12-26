package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.answer.AnswerSource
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
import app.notekea.core.notes.domain.WordForms

/**
 * Note passages that match some words, notes whose properties hold one, every note whose text writes them all,
 * and apart, the words of other notes that look like them.
 */
class SearchTool(
    private val passageSearch: PassageSearch,
    private val noteTextCache: NoteTextCache,
    private val wordForms: WordForms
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
        } + propertiesMatching(query, context) + writing(query, context, passages)

        if (lines.isEmpty()) return ToolResult("search \"$query\": nothing found.", true)

        return ToolResult(
            "search \"$query\":\n" + lines.joinToString("\n"),
            notes = shown.map { it.note.nameWithoutExtension }
        )
    }

    // The passages are the best few: a task about every note that mentions a word needs them all, by name (the
    // loop's fifth run tagged all six journal notes for "the ones that mention the garden" from four passages). "Every"
    // is those that write the words as asked; the words that look like them are told apart, as no code knows in every
    // language that "casas" is "casa" and "caso" is not.
    private suspend fun writing(
        query: String,
        context: ToolContext,
        passages: List<AnswerSource>
    ): List<String> {
        val words = wordsOf(query)
        if (words.isEmpty()) return emptyList()
        val said = words.joinToString(" ")

        val texts = noteTextCache
            .textsOf(context.vaultPath, context.lookedNotes)
            .mapValues { (_, text) -> text.body }

        // Looked for as letters first: few notes hold them, and only those are split into words.
        val written = texts.filterValues { text ->
            val folded = TextFolder.fold(text)
            words.all { it in folded } && TextFolder.missingIn(text, said).isEmpty()
        }

        val names = written.keys.map { it.bare() }.sorted()

        val every = names.takeIf { it.isNotEmpty() }?.let {
            "Every note that writes \"$said\" (${it.size}): ${CutList.inLine(it, WRITING_NOTES)}"
        }

        // In the languages of the task and of the passages found: those the word is likely in, told from a few texts
        // instead of from every note.
        val reader = wordForms.readerOf(listOf(context.task.text) + passages.map { it.text })
        val asked = TextFolder.writtenWords(query).filter { it.length >= MIN_WORD }.distinct()
        val near = NearWords(asked, reader).of(texts - written.keys)

        return listOfNotNull(every, nearLine(said, near))
    }

    // As many notes as the line above may name, all its words together; the words left out are counted.
    private fun nearLine(said: String, near: List<Pair<String, List<RelativePath>>>): String? {
        if (near.isEmpty()) return null

        val before = near.runningFold(0) { sum, (_, notes) -> sum + notes.size }
        val shown = near.zip(before).filter { (_, told) -> told < WRITING_NOTES }

        val lists = shown.joinToString("; ") { (found, told) ->
            val (word, notes) = found
            "\"$word\" (${notes.size}): ${CutList.inLine(notes.map { it.bare() }, WRITING_NOTES - told)}"
        }

        val left = near.size - shown.size
        val more = if (left > 0) "; more such words: $left" else ""

        return "Other notes write words that look like \"$said\", the same word or another: $lists$more"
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
