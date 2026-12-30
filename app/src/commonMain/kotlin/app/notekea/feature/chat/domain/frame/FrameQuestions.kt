package app.notekea.feature.chat.domain.frame

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf

internal class FrameQuestions(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    /**
     * Another field in this reply shifts the count the model gives, so other questions about the words go separately.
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

    /** Blank when the words only point at a note; null when the reply is not read. */
    suspend fun calledOf(task: String, words: String): String? = asked(
        FramePrompts.CALLED,
        calledText(task, words),
        "{\"type\":\"object\",\"properties\":{\"$CALLED\":{\"type\":\"string\"}},\"required\":[\"$CALLED\"]}",
        examples = FramePrompts.CALLED_EXAMPLES.map { (request, its, name) ->
            calledText(request, its) to "{\"$CALLED\":\"$name\"}"
        }
    )?.get(CALLED)

    private fun calledText(task: String, words: String): String = "Request: $task\nWords: $words"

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

    suspend fun otherLanguageOf(text: String, request: String): String? {
        val fields = asked(
            FramePrompts.LANGUAGES,
            "Note:\n${text.take(MOST_READ)}\n\nRequest: ${request.take(MOST_READ)}",
            textsSchema(NOTE, REQUEST)
        ) ?: return null

        val (note, own) = listOf(NOTE, REQUEST).map { fields[it].orEmpty().trim() }
        return note.takeIf { it.isNotEmpty() && own.isNotEmpty() && !it.equals(own, true) }
    }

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

    /** The model cannot say whether two words are one, so it writes each basic form and the code compares. */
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

        const val MOST_READ = 2_000
        const val TOKENS = 100

        const val EACH_FORM_TOKENS = 16
        const val SPARE_TOKENS = 16

        const val TRANSLATED_TOKENS = 600
    }
}
