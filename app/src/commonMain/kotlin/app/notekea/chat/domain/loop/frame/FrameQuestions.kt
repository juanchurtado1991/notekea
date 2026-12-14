package app.notekea.chat.domain.loop.frame

import app.notekea.chat.domain.prompt.EachNotePrompt
import app.notekea.chat.domain.tool.ModelJson
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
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
        val counts = FrameCount.entries.joinToString(separator = ",") { "\"${it.written}\"" }
        val things = "\"${FramePrompts.NOTE}\",\"${FramePrompts.ITEM}\",\"${FramePrompts.NEW}\""

        val fields = asked(
            system = FramePrompts.COUNT,
            user = "${remembered(memory = memory)}Request: $task",
            schema = "{\"type\":\"object\",\"properties\":{\"$COUNT\":{\"enum\":[$counts]}," +
                "\"$WORDS\":{\"type\":\"string\"},\"$WHICH\":{\"type\":\"string\"},\"$THING\":{\"enum\":[$things]}}," +
                "\"required\":[\"$COUNT\",\"$WORDS\",\"$WHICH\",\"$THING\"]}"
        ) ?: return null

        val count = FrameCount.entries.firstOrNull {
            it.written == fields[COUNT]
        } ?: return null

        return FrameCountReply(
            count = count,
            words = fields[WORDS].orEmpty(),
            which = fields[WHICH].orEmpty(),
            isItem = fields[THING] == FramePrompts.ITEM,
            isNew = fields[THING] == FramePrompts.NEW
        )
    }

    /**
     * The notes of [group] [task] could be about, each marked yes or no by the model and counted by the code
     * (`docs/loop-goal-plan.md`, step 2.2); null when the reply cannot be read.
     */
    suspend fun markedNotesOf(
        task: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): List<FrameCandidates.Candidate>? {
        val shown = FrameShown(
            notes = group.take(n = FramePrompts.MOST_MARKED),
            extra = emptyList()
        )

        val fields = marked(FramePrompts.MARK_NOTES, task, memory, shown) ?: return null

        return shown.markedNotesOf(fields = fields)
    }

    /** The shown note [task] is about; null when none is. */
    suspend fun pickOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): FrameCandidates.Candidate? = picked(
        system = FramePrompts.PICK,
        task = task,
        memory = memory,
        today = today,
        shown = FrameShown(notes = candidates, extra = listOf(FramePrompts.NOT_SAID))
    )?.let { (shown, fields) -> shown.noteOf(fields = fields) }

    /** The entries of [note] [task] could be about, each marked yes or no; null when the reply cannot be read. */
    suspend fun markedEntriesOf(
        task: String,
        note: FrameCandidates.Candidate,
        memory: List<MemoryLine>
    ): List<String>? {
        val shown = FrameShown(
            notes = listOf(note),
            extra = emptyList(),
            entries = note.entries.take(n = FramePrompts.MOST_MARKED)
        )

        val fields = marked(FramePrompts.MARK_ENTRIES, task, memory, shown) ?: return null

        return shown.markedEntriesOf(fields = fields)
    }

    /** Whether the note [name], of [text], meets what [task] says; null when the reply cannot be read. */
    suspend fun meetsOf(
        task: String,
        name: String,
        text: String,
        memory: List<MemoryLine>
    ): Boolean? {
        val fields = asked(
            system = FramePrompts.MEETS,
            user = "${remembered(memory = memory)}Note: $name\n${text.take(n = MOST_READ)}\n\nRequest: $task",
            schema = "{\"type\":\"object\",\"properties\":{\"$MEETS\":{\"enum\":[\"${FramePrompts.YES}\"," +
                "\"${FramePrompts.NO}\"]}},\"required\":[\"$MEETS\"]}"
        ) ?: return null

        return when (fields[MEETS]) {
            FramePrompts.YES -> true
            FramePrompts.NO -> false
            else -> null
        }
    }

    /** Whether the answer to [task] is told note by note, what each says; null when the reply cannot be read. */
    suspend fun isEachOf(task: String): Boolean? {
        val field = EachNotePrompt.EACH_FIELD

        val fields = asked(
            system = EachNotePrompt.EACH,
            user = "Request: $task",
            schema = "{\"type\":\"object\",\"properties\":{\"$field\":{\"enum\":[\"${FramePrompts.YES}\"," +
                "\"${FramePrompts.NO}\"]}},\"required\":[\"$field\"]}"
        ) ?: return null

        return when (fields[field]) {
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
        val shown = FrameShown(notes = candidates, extra = emptyList())

        val fields = asked(
            system = FramePrompts.SEVERAL,
            user = "${remembered(memory = memory)}${shown.text}\n\nRequest: $task",
            schema = shown.listSchema()
        ) ?: return null

        return shown.notesOf(fields = fields)
    }

    private suspend fun picked(
        system: String,
        task: String,
        memory: List<MemoryLine>,
        shown: FrameShown,
        today: String?
    ): Pair<FrameShown, Map<String, String>>? = asked(
        system = system,
        user = "${remembered(memory = memory)}${shown.text}\n\n${dated(today = today)}Request: $task",
        schema = shown.schema()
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
        system = system,
        user = "${remembered(memory = memory)}${shown.text}\n\nRequest: $task",
        schema = shown.marksSchema(),
        tokens = TOKENS + MARK_TOKENS * FramePrompts.MOST_MARKED
    )

    private suspend fun asked(
        system: String,
        user: String,
        schema: String,
        tokens: Int = TOKENS
    ): Map<String, String>? {
        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = listOf(
                    ChatMessage(role = ChatRole.SYSTEM, text = system),
                    ChatMessage(role = ChatRole.USER, text = user)
                ),
                options = GenerationOptions(
                    maxTokens = tokens,
                    temperature = 0f,
                    jsonSchema = schema
                )
            )
        } catch (_: LlmException) {
            return null
        }

        return modelJson.fields(json = json)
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
