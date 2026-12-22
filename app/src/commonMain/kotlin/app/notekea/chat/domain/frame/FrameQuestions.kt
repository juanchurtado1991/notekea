package app.notekea.chat.domain.frame

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.fieldsOf
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.memory.domain.MemoryLine

/**
 * The frame's questions to the model (`docs/agent-frame.md`), each a small choice under a grammar: how many things
 * a task means; which notes of a set, or entries of a note, it could be about, each marked; which note; which
 * several. Asked to pick one, a model never says "unclear": so it marks each one, and the code counts.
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

    /**
     * The notes of [group] [task] could be about, each marked yes or no by the model and counted by the code;
     * null when the reply cannot be read.
     */
    suspend fun markedNotesOf(
        task: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): List<FrameCandidates.Candidate>? {
        val shown = FrameShown(
            group.take(FramePrompts.MOST_MARKED),
            emptyList()
        )

        val fields = marked(FramePrompts.MARK_NOTES, task, memory, shown) ?: return null

        return shown.markedNotesOf(fields)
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

    /** The entries of [note] [task] could be about, each marked yes or no; null when the reply cannot be read. */
    suspend fun markedEntriesOf(
        task: String,
        note: FrameCandidates.Candidate,
        memory: List<MemoryLine>
    ): List<String>? {
        val shown = FrameShown(
            listOf(note),
            emptyList(),
            note.entries.take(FramePrompts.MOST_MARKED)
        )

        val fields = marked(FramePrompts.MARK_ENTRIES, task, memory, shown) ?: return null

        return shown.markedEntriesOf(fields)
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

    // A mark is about eight tokens of JSON: room for every one shown, so the reply is never cut short.
    private suspend fun marked(
        system: String,
        task: String,
        memory: List<MemoryLine>,
        shown: FrameShown
    ): Map<String, String>? = asked(
        system,
        "${remembered(memory)}${shown.text}\n\nRequest: $task",
        shown.marksSchema(),
        TOKENS + MARK_TOKENS * FramePrompts.MOST_MARKED
    )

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

    // The day the request is made on, so "yesterday's journal" names a note: only to pick one. Told it to mark
    // entries, a model takes the next appointment for "the appointment".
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

        // A note's text read to say whether it meets a request: its start, where what it is is written.
        const val MOST_READ = 2_000
        const val TOKENS = 100
        const val MARK_TOKENS = 10
    }
}
