package app.notekea.chat.domain.frame

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.fieldsOf
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines

/**
 * The frame's questions to the model, each a small choice under a grammar: how many things a task means; which note
 * it is about; which several; which name of the memory it says; which of its rivals it tells apart; whether a note
 * meets what it says.
 */
internal class FrameQuestions(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    /**
     * How many things [task] means, its own words for them, whether the thing is an item inside a note, and whether it
     * only points at its note.
     */
    suspend fun countOf(task: String, memory: List<MemoryLine>): FrameCountReply? {
        val counts = FrameCount.entries.joinToString(",") { "\"${it.written}\"" }
        val things = "\"${FramePrompts.NOTE}\",\"${FramePrompts.ITEM}\",\"${FramePrompts.NEW}\""
        val pointed = "\"${FramePrompts.YES}\",\"${FramePrompts.NO}\""

        val fields = asked(
            FramePrompts.COUNT,
            "${remembered(memory)}Request: $task",
            "{\"type\":\"object\",\"properties\":{\"$COUNT\":{\"enum\":[$counts]}," +
                "\"$WORDS\":{\"type\":\"string\"},\"$WHICH\":{\"type\":\"string\"},\"$THING\":{\"enum\":[$things]}," +
                "\"$POINTED\":{\"enum\":[$pointed]}}," +
                "\"required\":[\"$COUNT\",\"$WORDS\",\"$WHICH\",\"$THING\",\"$POINTED\"]}"
        ) ?: return null

        val count = FrameCount.entries.firstOrNull {
            it.written == fields[COUNT]
        } ?: return null

        return FrameCountReply(
            count,
            fields[WORDS].orEmpty(),
            fields[WHICH].orEmpty(),
            fields[THING] == FramePrompts.ITEM,
            fields[THING] == FramePrompts.NEW,
            fields[POINTED] == FramePrompts.YES
        )
    }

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

    /** [said] in [language], by a model not shown the note, whose lines it would copy; null when it is unread. */
    suspend fun saidIn(language: String, said: SaidWords): SaidWords? {
        val fields = asked(
            FramePrompts.SAID,
            "Language: $language\nWords for the thing: ${said.thing}\nRequest: ${said.request.take(MOST_READ)}",
            textsSchema(REQUEST, WORDS),
            SAID_TOKENS
        ) ?: return null

        val words = SaidWords(fields[WORDS].orEmpty(), fields[REQUEST].orEmpty())
        val isLeftOut = words.thing.isBlank() && said.thing.isNotBlank()
        return words.takeIf { it.request.isNotBlank() && !isLeftOut }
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
        val shown = names.map { (name, _) -> "\"$name\"" }
        return numberOf(FramePrompts.NAMED, "Names", shown, task)?.let { names[it].second }
    }

    /**
     * The one of [rivals] that [task] tells from the others by a word for its folder or its name, in any form: "la
     * receta de lasaña" is Recetas/Lasaña, not Compras/Lasaña. Null when it tells none, or is not read.
     */
    suspend fun toldOf(task: String, rivals: List<FrameCandidates.Candidate>): FrameCandidates.Candidate? {
        val shown = rivals.map { FrameCandidates.optionOf(it) }
        return numberOf(FramePrompts.TOLD, "Notes", shown, task)?.let { rivals[it] }
    }

    // The place among [shown], listed by number under [heading], of the one [task] says; null when it says none.
    private suspend fun numberOf(
        system: String,
        heading: String,
        shown: List<String>,
        task: String
    ): Int? {
        if (shown.isEmpty()) return null

        val listed = shown.mapIndexed { index, one -> "${index + 1}: $one" }.joinToString("\n")
        val ids = (shown.indices.map { "${it + 1}" } + FramePrompts.NONE).joinToString(",") { "\"$it\"" }

        val fields = asked(
            system,
            "$heading:\n$listed\n\nRequest: $task",
            "{\"type\":\"object\",\"properties\":{\"$NAME\":{\"enum\":[$ids]}},\"required\":[\"$NAME\"]}"
        )

        return fields
            ?.get(NAME)
            ?.toIntOrNull()
            ?.let { it - 1 }
            ?.takeIf { it in shown.indices }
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
        tokens: Int = TOKENS
    ): Map<String, String>? {
        return ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            listOf(
                ChatMessage(ChatRole.SYSTEM, system),
                ChatMessage(ChatRole.USER, user)
            ),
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
        const val POINTED = "pointed"
        const val MEETS = "meets"
        const val NOTE = "note"
        const val REQUEST = "request"
        const val NAME = "name"

        // A note's text read to say whether it meets a request: its start, where what it is is written.
        const val MOST_READ = 2_000
        const val TOKENS = 100

        // A request said whole again, with its words for the thing. One that does not fit is unread, and asked about.
        const val SAID_TOKENS = 600
    }
}
