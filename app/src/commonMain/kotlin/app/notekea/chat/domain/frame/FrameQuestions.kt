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
        schema: String
    ): Map<String, String>? {
        return ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            listOf(
                ChatMessage(ChatRole.SYSTEM, system),
                ChatMessage(ChatRole.USER, user)
            ),
            TOKENS,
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
        const val NAME = "name"

        // A note's text read to say whether it meets a request: its start, where what it is is written.
        const val MOST_READ = 2_000
        const val TOKENS = 100
    }
}
