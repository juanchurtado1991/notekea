package app.notekea.chat.domain.finish

import app.notekea.chat.domain.answer.SumsChecked
import app.notekea.chat.domain.prompt.AnswerLinks
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.chat.domain.prompt.ToolTraces
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText

/**
 * The answer agent mode ends a question with, written from what its moves found and nothing else: shaped with
 * Markdown, and saying what the notes do not hold instead of filling it in.
 */
internal class AgentFinalAnswer(private val llmEngine: LlmEngine) {
    private val heldReader = HeldReader(llmEngine)
    private val answerNames = AnswerNames(llmEngine)

    // The person's memory is true as the notes are ("my sister" is Rosa). An answer from the web has more room, as its
    // links take it. Of no note: its frame found none the task is about, and no tool worked a figure out.

    /**
     * The answer to [task] from [found], kept to its [conclusion]; the move's own [summary], never a held draft, when
     * it looked nothing up or the model fails, and with none the model's failure. Of no note ([isOfNoNote]), one
     * saying the notes lack it stands; of each of several ([isOfEach]), a short one still tells of them all. When the
     * note the task means was read ([isMeantRead]), a conclusion it backs is never told as not found; one that
     * tells of a change is, when none was made ([isUnchanged]).
     * One that gives figures nothing backs ([madeUpIn]) is asked for once without them ([backedOf]), beside a [summary]
     * that gives none.
     */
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
        // "(search … again: its result is above)" is no result.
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

        // The conclusion's names, read when an answer may have lost one, and once for all of them.
        val names = mutableMapOf<String, List<String>>()

        val written = try {
            streamed(messages, room, onText)
        } catch (failed: LlmException) {
            return failedOf(summary, failed.error, held)
        }

        val isSlip = AnswerPrompt.isNotFoundReply(written) && isStanding(task, summary, found, held)

        if (isSlip) onText(summary)
        val first = if (isSlip) summary else written

        // An answer asked short leaves facts out as asked, but none of the notes asked about: a quick summary of
        // October's meetings must still tell every meeting its conclusion told.
        val isBrief = short.isNotEmpty()
        val isLeft = (isBrief && !isOfEach) || AnswerPrompt.isNotFoundReply(first)

        val told = if (isLeft) {
            first
        } else {
            keptOf(
                task,
                first,
                messages,
                // What a task of no note lacks is not pushed back in: a trip "in April" would be told as the best time
                // to visit, over the answer that said the notes lack it.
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

        // Sums written out are done again: a small model adds badly.
        val corrected = SumsChecked.corrected(kept)

        // The answer may add what the notes write beside the fact asked, and has added a total no one worked out.
        val isBacked =
            summary.isBlank() ||
                madeUpIn(corrected).isEmpty() ||
                madeUpIn(summary).isNotEmpty()

        val text = if (isBacked) {
            corrected
        } else {
            backedOf(task, corrected, summary, messages, looked, room, names.values.flatten(), onText, madeUpIn)
        }

        return FoundAnswer(cleaned(text, looked, task).ifEmpty { summary }, held)
    }

    /** [answer] without the tools' own words, nor a link to where [found] and the [task] never were. */
    fun cleaned(answer: String, found: List<Found>, task: TurnTask): String = AnswerLinks.kept(
        ToolTraces.without(answer),
        (Found.textsOf(found) + task.text).joinToString("\n")
    )

    // Whether the move's own [summary] (never a held draft) stands over a not found reply written from the same
    // results, which said they hold what is asked: all of it, or part, when what was found writes its names and
    // figures. "What do you think of this trip?" is only part held by the trip's note, as no note writes an opinion.
    private suspend fun isStanding(task: TurnTask, summary: String, found: List<String>, held: Held?): Boolean = when {
        AnswerPrompt.isNotFoundReply(summary) -> false
        held == Held.PART -> answerNames.isBacked(task.text, summary, found + task.text)
        else -> held == Held.ALL
    }

    // [answer] without the figures nothing backs: asked for once so, or the move's own [summary] unless that second one
    // gives none of them and loses less of what both held and was found, the [names] already read included. A total
    // made up is worse than a detail left out.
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

        val second = SumsChecked.corrected(again).takeUnless {
            it.isBlank() || AnswerPrompt.isNotFoundReply(it) || madeUpIn(it).isNotEmpty()
        }

        val kept = listOfNotNull(SumsChecked.corrected(summary), second).minBy { text ->
            val lost = listOf(answer, summary).flatMap { draft ->
                AnswerFacts.lost(draft, looked, text, task.newest.words) + AnswerFacts.notesLost(draft, looked, text)
            }

            lost.distinct().size + names.count { !AnswerFacts.isNameIn(it, text) }
        }

        onText(kept)
        return kept
    }

    // A model that fails on the answer leaves the move's own [summary]; with none, its [failure] ends the turn: an
    // empty answer would read as the notes lacking it, and offer the web.
    private fun failedOf(
        summary: String,
        failure: LlmError,
        held: Held?
    ): FoundAnswer = FoundAnswer(
        summary,
        held,
        failure.takeIf { summary.isBlank() }
    )

    // Written twice and still short of a note, an answer gives way to the move's own, when that one leaves out none
    // the answer tells of and what was found backs it.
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

    // The dates and figures of the conclusion the found text backs, lost in the answer, are asked for once: told to
    // keep them, a model may still answer "no dated task" over the two it drafted. The second answer stands only
    // when it is one and loses fewer; a not found reply is never pushed into an answer, and a second that does not
    // fit the context leaves the first.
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

        // A name the conclusion sets aside is not lost: "Atomic Habits is ticked", of the books still to read.
        val written = names.getOrPut(conclusion) { answerNames.of(task.text, conclusion)?.gives.orEmpty() }
        return figures + capitals.filter { word -> written.any { AnswerFacts.isNameIn(word, it) } }
    }

    // The answer [messages] ask for, shown as it is written, as an answer from the notes always was; a failing model
    // throws its LlmException.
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

                // The not found reply is said as one, never shown as it is written.
                val text = written.toString()
                val isMark = AnswerPrompt.NOT_FOUND.startsWith(text.trim()) || AnswerPrompt.opensNotFound(text)
                if (!isMark) onText(text)
            }

        return written.toString()
    }

    // How much of the task what was [looked] up holds: nothing when every search came back empty, else asked.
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
        /** Said before a result kept aside and made again, which is then shown whole once more. */
        const val SHOWN_AGAIN = "(Made again: its result was kept aside, so here it is whole.)\n"

        private const val ANSWER_TOKENS = 700

        // A recipe with its page linked in every line is cut short at 700.
        private const val WEB_ANSWER_TOKENS = 1_200
    }
}
