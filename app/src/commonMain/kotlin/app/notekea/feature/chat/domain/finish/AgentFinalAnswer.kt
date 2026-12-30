package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.feature.chat.domain.prompt.ToolTraces
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.TurnTask

internal class AgentFinalAnswer(private val llmEngine: LlmEngine, modelJson: ModelJson) {
    private val heldReader = HeldReader(llmEngine, modelJson)
    private val answerNames = AnswerNames(llmEngine, modelJson)

    suspend fun written(
        task: TurnTask,
        found: List<Found>,
        summary: String,
        memory: List<String>,
        onText: suspend (String) -> Unit,
        language: String? = null,
        conclusion: String = summary,
        isFromWeb: Boolean = false,
        isOfNoNote: Boolean = false,
        isOfEach: Boolean = false,
        short: String = "",
        isMeantRead: Boolean = false,
        isUnchanged: Boolean = false,
        madeUpIn: (String) -> List<String> = { emptyList() }
    ): FoundAnswer {
        val looked = found.filter { it.isResult }
        if (looked.isEmpty()) return FoundAnswer(summary)
        val found = saidOf(memory = memory) + Found.textsOf(looked)
        val held = heldOf(task.text, looked, found, conclusion, isMeantRead, isUnchanged)
        if (held == Held.NOTHING) return FoundAnswer("", held)

        val messages = FoundAnswerPrompt.answer(
            task.text,
            found,
            conclusion,
            language,
            short
        )

        val room = if (isFromWeb) WEB_ANSWER_TOKENS else ANSWER_TOKENS

        val names = mutableMapOf<String, List<String>>()

        val written = try {
            streamed(messages, room, onText)
        } catch (failed: LlmException) {
            return failedOf(summary, failed.error, held)
        }

        val isSlip = AnswerPrompt.isNotFoundReply(written) && isStanding(task, summary, found, held)

        if (isSlip) onText(summary)
        val first = if (isSlip) summary else written

        val isBrief = short.isNotEmpty()
        val isLeft = (isBrief && !isOfEach) || AnswerPrompt.isNotFoundReply(first)

        val told = if (isLeft) {
            first
        } else {
            keptOf(
                task,
                first,
                messages,
                if (held != Held.ALL && isOfNoNote) "" else conclusion,
                looked,
                isBrief,
                room,
                names,
                onText
            )
        }

        val isShort =
            isBrief &&
                !isLeft &&
                isShortOfNotes(task, told, summary, looked)

        if (isShort) onText(summary)
        val kept = if (isShort) summary else told

        val isBacked =
            summary.isBlank() ||
                madeUpIn(kept).isEmpty() ||
                madeUpIn(summary).isNotEmpty()

        val text = if (isBacked) {
            kept
        } else {
            backedOf(task, kept, summary, messages, looked, room, names.values.flatten(), onText, madeUpIn)
        }

        return FoundAnswer(ToolTraces.without(text).ifEmpty { summary }, held)
    }

    private suspend fun isStanding(task: TurnTask, summary: String, found: List<String>, held: Held?): Boolean = when {
        AnswerPrompt.isNotFoundReply(summary) -> false
        held == Held.PART -> answerNames.isBacked(task.text, summary, found + task.text)
        else -> held == Held.ALL
    }

    private suspend fun backedOf(
        task: TurnTask,
        answer: String,
        summary: String,
        messages: List<ChatMessage>,
        looked: List<Found>,
        room: Int,
        names: List<String>,
        onText: suspend (String) -> Unit,
        madeUpIn: (String) -> List<String>
    ): String {
        val again = try {
            streamed(messages + FoundAnswerPrompt.without(answer, madeUpIn(answer)), room, onText)
        } catch (_: LlmException) {
            ""
        }

        val second = again.takeUnless {
            it.isBlank() || AnswerPrompt.isNotFoundReply(it) || madeUpIn(it).isNotEmpty()
        }

        val kept = listOfNotNull(summary, second).minBy { text ->
            val lost = listOf(answer, summary).flatMap { draft ->
                AnswerFacts.lost(draft, looked, text, task.newest.words) + AnswerFacts.notesLost(draft, looked, text)
            }

            lost.distinct().size + names.count { !AnswerFacts.isNameIn(it, text) }
        }

        onText(kept)
        return kept
    }

    private fun failedOf(
        summary: String,
        failure: LlmError,
        held: Held?
    ): FoundAnswer = FoundAnswer(
        summary,
        held,
        failure.takeIf { summary.isBlank() }
    )

    private suspend fun isShortOfNotes(
        task: TurnTask,
        answer: String,
        summary: String,
        looked: List<Found>
    ): Boolean {
        val lost = AnswerFacts.notesLost(summary, looked, answer)
        val dropped = AnswerFacts.notesLost(answer, looked, summary)

        return lost.isNotEmpty() &&
            dropped.isEmpty() &&
            answerNames.isBacked(task.text, summary, Found.textsOf(looked))
    }

    private suspend fun keptOf(
        task: TurnTask,
        first: String,
        messages: List<ChatMessage>,
        conclusion: String,
        looked: List<Found>,
        isBrief: Boolean,
        room: Int,
        names: MutableMap<String, List<String>>,
        onText: suspend (String) -> Unit
    ): String {
        val lost = lostOf(task, first, conclusion, looked, isBrief, names)
        if (lost.isEmpty()) return first

        val second = try {
            streamed(
                messages + FoundAnswerPrompt.again(first, lost),
                room,
                onText
            )
        } catch (_: LlmException) {
            null
        }

        if (second == null) {
            onText(first)
            return first
        }

        val isBetter = !AnswerPrompt.isNotFoundReply(second) &&
            lostOf(task, second, conclusion, looked, isBrief, names).size < lost.size

        if (!isBetter) onText(first)
        return if (isBetter) second else first
    }

    private suspend fun lostOf(
        task: TurnTask,
        answer: String,
        conclusion: String,
        looked: List<Found>,
        isBrief: Boolean,
        names: MutableMap<String, List<String>>
    ): List<String> {
        if (isBrief) return AnswerFacts.notesLost(conclusion, looked, answer)

        val asked = task.newest.words
        val capitals = AnswerFacts.capitalsLost(conclusion, looked, answer, asked)
        val figures = AnswerFacts.lost(conclusion, looked, answer, asked)
        if (capitals.isEmpty()) return figures

        val written = names.getOrPut(conclusion) { answerNames.of(task.text, conclusion)?.gives.orEmpty() }
        return figures + capitals.filter { word -> written.any { AnswerFacts.isNameIn(word, it) } }
    }

    private suspend fun streamed(
        messages: List<ChatMessage>,
        room: Int,
        onText: suspend (String) -> Unit
    ): String {
        val written = StringBuilder()

        ReplyText
            .piecesOf(llmEngine, messages, GenerationOptions(room, 0f))
            .collect { piece ->
                written.append(piece)

                // The not-found reply must never be shown while it streams.
                val text = written.toString()
                val isMark = AnswerPrompt.NOT_FOUND.startsWith(text.trim()) || AnswerPrompt.opensNotFound(text)
                if (!isMark) onText(text)
            }

        return written.toString()
    }

    private suspend fun heldOf(
        task: String,
        looked: List<Found>,
        found: List<String>,
        summary: String,
        isMeantRead: Boolean,
        isUnchanged: Boolean
    ): Held? {
        val isEmptyHanded = looked.all {
            it.result.isEmpty
        }

        return if (isEmptyHanded) {
            Held.NOTHING
        } else {
            heldReader.of(task, found, summary, isMeantRead, isUnchanged)
        }
    }

    private fun saidOf(memory: List<String>): List<String> = if (memory.isEmpty()) {
        emptyList()
    } else {
        listOf(
            "read \"Memory\" (what the person told the chat before, as true as the notes):\n" +
                memory.joinToString("\n") { "- $it" }
        )
    }

    companion object {
        const val SHOWN_AGAIN = "(Made again: its result was kept aside, so here it is whole.)\n"

        private const val ANSWER_TOKENS = 700

        private const val WEB_ANSWER_TOKENS = 1_200
    }
}
