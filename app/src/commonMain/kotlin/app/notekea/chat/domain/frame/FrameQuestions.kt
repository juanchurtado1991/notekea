package app.notekea.chat.domain.frame

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.fieldsOf
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.TextFolder

/**
 * The frame's questions to the model, each a small choice under a grammar: how many things a task means; which note
 * it is about; which several; which name of the memory it says; whether a note meets what it says.
 */
internal class FrameQuestions(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    /**
     * How many things [task] means, its own words for them, and whether the thing is an item inside a note. Another
     * field in this reply moves the ones there are: one more of its words made items of whole notes. What else is
     * asked of the words has a question of its own ([calledOf]).
     */
    suspend fun countOf(task: String, memory: List<MemoryLine>): FrameCountReply? {
        val counts = FrameCount.entries.joinToString(",") { "\"${it.written}\"" }
        val things = "\"${FramePrompts.NOTE}\",\"${FramePrompts.ITEM}\",\"${FramePrompts.NEW}\""

        val fields = asked(
            FramePrompts.COUNT,
            "${remembered(memory)}Request: $task",
            "{\"type\":\"object\",\"properties\":{\"$COUNT\":{\"enum\":[$counts]}," +
                "\"$WORDS\":{\"type\":\"string\"},\"$WHICH\":{\"type\":\"string\"},\"$THING\":{\"enum\":[$things]}}," +
                "\"required\":[\"$COUNT\",\"$WORDS\",\"$WHICH\",\"$THING\"]}"
        ) ?: return null

        val count = FrameCount.entries.firstOrNull {
            it.written == fields[COUNT]
        } ?: return null

        return FrameCountReply(
            count,
            fields[WORDS].orEmpty(),
            fields[WHICH].orEmpty(),
            fields[THING] == FramePrompts.ITEM,
            fields[THING] == FramePrompts.NEW
        )
    }

    /**
     * The [words] of [task] for its thing without those that only say it is a note, blank when it only points at one;
     * null when the reply is not read. One short call more, for the requests whose words are no name of a note as they
     * are ([NoteNames.isNamed]): about a second on the Mac it was measured on.
     */
    suspend fun calledOf(task: String, words: String): String? = asked(
        FramePrompts.CALLED,
        calledText(task, words),
        "{\"type\":\"object\",\"properties\":{\"$CALLED\":{\"type\":\"string\"}},\"required\":[\"$CALLED\"]}",
        examples = FramePrompts.CALLED_EXAMPLES.map { (request, its, name) ->
            calledText(request, its) to "{\"$CALLED\":\"$name\"}"
        }
    )?.get(CALLED)

    private fun calledText(task: String, words: String): String = "Request: $task\nWords: $words"

    /** The shown note [task] is about; null when none is. */
    suspend fun pickOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): FrameCandidates.Candidate? = picked(
        FramePrompts.PICK,
        task,
        memory,
        today = today,
        shown = FrameShown(candidates, listOf(FramePrompts.NOT_SAID))
    )?.let { (shown, fields) -> shown.noteOf(fields) }

    /** Whether the note [name], of [text], meets what [task] says; null when the reply cannot be read. */
    suspend fun meetsOf(
        task: String,
        name: String,
        text: String,
        memory: List<MemoryLine>
    ): Boolean? {
        val fields = asked(
            FramePrompts.MEETS,
            "${remembered(memory)}Note: $name\n${text.take(MOST_READ)}\n\nRequest: $task",
            "{\"type\":\"object\",\"properties\":{\"$MEETS\":{\"enum\":[\"${FramePrompts.YES}\"," +
                "\"${FramePrompts.NO}\"]}},\"required\":[\"$MEETS\"]}"
        ) ?: return null

        return when (fields[MEETS]) {
            FramePrompts.YES -> true
            FramePrompts.NO -> false
            else -> null
        }
    }

    /** The language the note of [text] is written in, when [request] is in another; null when it is not, or unread. */
    suspend fun otherLanguageOf(text: String, request: String): String? {
        val fields = asked(
            FramePrompts.LANGUAGES,
            "Note:\n${text.take(MOST_READ)}\n\nRequest: ${request.take(MOST_READ)}",
            textsSchema(NOTE, REQUEST)
        ) ?: return null

        val (note, own) = listOf(NOTE, REQUEST).map { fields[it].orEmpty().trim() }
        return note.takeIf { it.isNotEmpty() && own.isNotEmpty() && !it.equals(own, true) }
    }

    /** [own] in [language], by a model not shown the note, whose lines it would copy; null when it is unread. */
    suspend fun translated(own: Wording, language: String): Wording? {
        val fields = asked(
            FramePrompts.TRANSLATE,
            "Translate into $language.\nRequest: ${own.request.take(MOST_READ)}\nWords: ${own.thing}",
            textsSchema(REQUEST, WORDS),
            TRANSLATED_TOKENS
        ) ?: return null

        val translated = Wording(fields[WORDS].orEmpty(), fields[REQUEST].orEmpty())
        val isLeftOut = translated.thing.isBlank() && own.thing.isNotBlank()
        return translated.takeIf { it.request.isNotBlank() && !isLeftOut }
    }

    /**
     * Which of [pairs], a word of the thing of [wording] and one a note writes, are one word, and which are two. The
     * model is not asked that, which it cannot say: it writes the basic form of each, and the code compares the two.
     * The note's words are told as they are [written] there, alone. A form missing, or a reply unread, leaves the pair
     * unknown.
     */
    suspend fun sameWordsOf(
        pairs: List<Pair<String, String>>,
        wording: Wording,
        written: String
    ): SameWords {
        val texts = "${wording.request}\n${wording.thing}".lines()

        val shown = pairs.associateWith { (said, its) ->
            val text = texts.firstOrNull { said in FrameWords.everyOf(it) }.orEmpty()
            "\"${FrameWords.asWrittenIn(text, said)}\", in: ${text.take(MOST_READ)}" to
                "\"${FrameWords.asWrittenIn(written, its)}\""
        }

        val words = (shown.values.map { it.first } + shown.values.map { it.second }).distinct()
        val ids = words.indices.map { "\"${it + 1}\"" }

        val fields = asked(
            FramePrompts.FORMS,
            words.withIndex().joinToString("\n") { (index, word) -> "${index + 1}: $word" },
            "{\"type\":\"object\",\"properties\":{${ids.joinToString(",") { "$it:{\"type\":\"string\"}" }}}," +
                "\"required\":[${ids.joinToString(",")}]}",
            words.size * EACH_FORM_TOKENS + SPARE_TOKENS
        ).orEmpty()

        val formOf = { word: String -> TextFolder.fold(fields["${words.indexOf(word) + 1}"].orEmpty().trim()) }

        val (same, apart) = shown
            .filterValues { (said, its) -> formOf(said).isNotEmpty() && formOf(its).isNotEmpty() }
            .entries
            .partition { (_, asked) -> formOf(asked.first) == formOf(asked.second) }

        return SameWords.same(same.map { it.key }.toSet()) + SameWords.apart(apart.map { it.key }.toSet())
    }

    private fun textsSchema(one: String, other: String): String =
        "{\"type\":\"object\",\"properties\":{\"$one\":{\"type\":\"string\"},\"$other\":{\"type\":\"string\"}}," +
            "\"required\":[\"$one\",\"$other\"]}"

    /** The notes [task] names, each of them; null when the reply cannot be read. */
    suspend fun severalOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): List<FrameCandidates.Candidate>? {
        val shown = FrameShown(candidates, emptyList())

        val fields = asked(
            FramePrompts.SEVERAL,
            "${remembered(memory)}${shown.text}\n\nRequest: $task",
            shown.listSchema()
        ) ?: return null

        return shown.notesOf(fields)
    }

    /**
     * The note of the one of [names] that [task] says, whatever small words it says it with: "my garden budget" is
     * "the garden budget". Null, with nothing asked, when there is no name, and when it says none or is not read.
     */
    suspend fun namedOf(
        task: String,
        names: List<Pair<String, FrameCandidates.Candidate>>
    ): FrameCandidates.Candidate? {
        if (names.isEmpty()) return null

        val listed = names.withIndex().joinToString("\n") { (index, named) -> "${index + 1}: \"${named.first}\"" }
        val ids = (names.indices.map { "${it + 1}" } + FramePrompts.NONE).joinToString(",") { "\"$it\"" }

        val fields = asked(
            FramePrompts.NAMED,
            "Names:\n$listed\n\nRequest: $task",
            "{\"type\":\"object\",\"properties\":{\"$NAME\":{\"enum\":[$ids]}},\"required\":[\"$NAME\"]}"
        )

        return fields
            ?.get(NAME)
            ?.toIntOrNull()
            ?.let { names.getOrNull(it - 1) }
            ?.second
    }

    private suspend fun picked(
        system: String,
        task: String,
        memory: List<MemoryLine>,
        shown: FrameShown,
        today: String?
    ): Pair<FrameShown, Map<String, String>>? = asked(
        system,
        "${remembered(memory)}${shown.text}\n\n${dated(today)}Request: $task",
        shown.schema()
    )?.let {
        shown to it
    }

    private suspend fun asked(
        system: String,
        user: String,
        schema: String,
        tokens: Int = TOKENS,
        examples: List<Pair<String, String>> = emptyList()
    ): Map<String, String>? {
        val shown = examples.flatMap { (given, reply) ->
            listOf(ChatMessage(ChatRole.USER, given), ChatMessage(ChatRole.ASSISTANT, reply))
        }

        return ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            listOf(ChatMessage(ChatRole.SYSTEM, system)) + shown + ChatMessage(ChatRole.USER, user),
            tokens,
            schema
        )
    }

    // The day the request is made on, so "yesterday's journal" names a note.
    private fun dated(today: String?): String = today?.let { "Today: $it\n" }.orEmpty()

    private fun remembered(memory: List<MemoryLine>): String = MemoryLines
        .given(memory)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(
            separator = "\n",
            prefix = "What the person's memory says:\n",
            postfix = "\n\n"
        ) { "- ${it.text}" }
        .orEmpty()

    private companion object {
        const val COUNT = "count"
        const val WORDS = "words"
        const val THING = "thing"
        const val WHICH = "which"
        const val CALLED = "named"
        const val MEETS = "meets"
        const val NOTE = "note"
        const val REQUEST = "request"
        const val NAME = "name"

        // A note's text read to say whether it meets a request: its start, where what it is is written.
        const val MOST_READ = 2_000
        const val TOKENS = 100

        // A word's form with its number and its marks, in a language of long words.
        const val EACH_FORM_TOKENS = 16
        const val SPARE_TOKENS = 16

        // A request said whole again, with its words for the thing. One that does not fit is unread, and asked about.
        const val TRANSLATED_TOKENS = 600
    }
}
