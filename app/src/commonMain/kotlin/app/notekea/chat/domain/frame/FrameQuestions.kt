package app.notekea.chat.domain.frame

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.fieldsOf
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.memory.domain.MemoryLine

/**
 * The frame's questions to the model, each a small choice under a grammar: how many things a task means; which note
 * it is about, and which line of it; which several; whether a note meets what it says.
 */
internal class FrameQuestions(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    /** How many things [task] means, its own words for them, and whether the thing is an item inside a note. */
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

    /** The one of [entries], of the note [name], [task] is about; null when it is none of them, or any. */
    suspend fun entryOf(
        task: String,
        name: String,
        entries: List<FrameEntry>,
        memory: List<MemoryLine>,
        today: String?
    ): FrameEntry? {
        val ids = entries.indices.map { "$ENTRY_ID${it + 1}" }

        val shown = ids.zip(entries) { id, entry ->
            val under = if (entry.section.isEmpty()) "" else " (${entry.section})"
            "$id ${entry.line}$under"
        }

        val fields = asked(
            FramePrompts.ENTRY,
            "${remembered(memory)}Note: $name\n${shown.joinToString("\n")}\n\n${dated(today)}Request: $task",
            FrameShown.pickSchemaOf((ids + FramePrompts.NOT_SAID).map { "\"$it\"" })
        )

        return entries.getOrNull(ids.indexOf(fields?.get(FrameShown.PICK).orEmpty()))
    }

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

    private fun remembered(memory: List<MemoryLine>): String = memory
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
        const val MEETS = "meets"
        const val ENTRY_ID = "E"

        // A note's text read to say whether it meets a request: its start, where what it is is written.
        const val MOST_READ = 2_000
        const val TOKENS = 100
    }
}
