package app.notekea.chat.domain.finish

import app.notekea.chat.domain.answer.SumsChecked
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.prompt.AnswerLinks
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.chat.domain.prompt.ToolTraces
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException

/**
 * The answer agent mode ends a question with, written from what its moves found and nothing else (the developer's
 * smoke of 2026-11-13): shaped with Markdown, and saying what the notes do not hold instead of filling it in.
 */
internal class AgentFinalAnswer(private val llmEngine: LlmEngine) {
    private val heldReader = HeldReader(llmEngine = llmEngine)

    // The person's memory is true as the notes are ("my sister" is Rosa). An answer from the web has more room, as its
    // links take it. Of no note: its frame found none the task is about, and no tool worked a figure out.

    /**
     * The answer to [task] from [found], kept to its [conclusion]; the move's own [summary], never a held draft, when
     * it looked nothing up or the model fails, and with none the model's failure. Of no note ([isOfNoNote]), one
     * saying the notes lack it stands; of each of several ([isOfEach]), a short one still tells of them all.
     */
    suspend fun written(
        task: String,
        found: List<String>,
        summary: String,
        memory: List<String>,
        onText: suspend (String) -> Unit,
        language: String? = null,
        conclusion: String = summary,
        isFromWeb: Boolean = false,
        isOfNoNote: Boolean = false,
        isOfEach: Boolean = false,
        short: String = ""
    ): FoundAnswer {
        // "(search … again: its result is above)" is no result.
        val looked = found.filter { isResult(entry = it) }
        if (looked.isEmpty()) return FoundAnswer(text = summary)
        val found = saidOf(memory = memory) + looked
        val held = heldOf(task = task, looked = looked, found = found, summary = conclusion)
        if (held == Held.NOTHING) return FoundAnswer(text = "", held = held)

        val messages = FoundAnswerPrompt.answer(
            task = task,
            found = found,
            conclusion = conclusion,
            language = language,
            short = short
        )

        val room = if (isFromWeb) WEB_ANSWER_TOKENS else ANSWER_TOKENS

        val written = try {
            streamed(messages = messages, room = room, onText = onText)
        } catch (failed: LlmException) {
            return failedOf(summary = summary, failure = failed.error, held = held)
        }

        // Said to hold it all, a not found reply written from it is a slip, and the move's own answer from the same
        // results stands (never a held draft): "summarize all my book notes" read the five books and answered each,
        // then the answer written from them was NOT_FOUND (suite3 26, batch 17h).
        val isSlip =
            held == Held.ALL &&
                AnswerPrompt.isNotFoundReply(text = written) &&
                !AnswerPrompt.isNotFoundReply(text = summary)

        if (isSlip) onText(summary)
        val first = if (isSlip) summary else written

        // An answer asked short leaves facts out as asked, but none of the notes asked about: the quick summary of
        // October's meetings lost one of the five its conclusion told (held-out 11, 2026-12-16).
        val isBrief = short.isNotEmpty()
        val isLeft = (isBrief && !isOfEach) || AnswerPrompt.isNotFoundReply(text = first)

        val told = if (isLeft) {
            first
        } else {
            keptOf(
                task = task,
                first = first,
                messages = messages,
                // What a task of no note lacks is not pushed back in: a trip "in April" was told as the best time to
                // visit, over the answer that said the notes lack it (fresh web 2, 2026-12-16).
                conclusion = if (held != Held.ALL && isOfNoNote) "" else conclusion,
                looked = looked,
                isBrief = isBrief,
                room = room,
                onText = onText
            )
        }

        val isShort =
            isBrief &&
                !isLeft &&
                isShortOfNotes(answer = told, summary = summary, looked = looked)

        if (isShort) onText(summary)
        val kept = if (isShort) summary else told

        // Sums written out are done again: a small model adds badly.
        val text = SumsChecked.corrected(text = kept)

        val answer = AnswerLinks
            .kept(
                answer = ToolTraces.without(answer = text),
                known = (looked + task).joinToString(separator = "\n")
            )
            .ifEmpty { summary }

        return FoundAnswer(text = answer, held = held)
    }

    // A model that fails on the answer leaves the move's own [summary]; with none, its [failure] ends the turn: an
    // empty answer read as the notes lacking it, and the web was offered (the review of 2026-12-19, L1).
    private fun failedOf(
        summary: String,
        failure: LlmError,
        held: Held?
    ): FoundAnswer = FoundAnswer(
        text = summary,
        held = held,
        failure = failure.takeIf { summary.isBlank() }
    )

    // Written twice and still short of a note, an answer gives way to the move's own, when that one leaves out none
    // the answer tells of and what was found backs it.
    private fun isShortOfNotes(answer: String, summary: String, looked: List<String>): Boolean {
        val lost = AnswerFacts.notesLost(conclusion = summary, found = looked, answer = answer)
        val dropped = AnswerFacts.notesLost(conclusion = answer, found = looked, answer = summary)

        return lost.isNotEmpty() &&
            dropped.isEmpty() &&
            AnswerFacts.isBacked(answer = summary, sources = looked)
    }

    // The dates and figures of the conclusion the found text backs, lost in the answer, are asked for once: told to
    // keep them, the 12B still answered "no dated task" over the two it had drafted (batch 13, 2026-12-12). The
    // second answer stands only when it is one and loses fewer; a not found reply is never pushed into an answer, and
    // a second that does not fit the context leaves the first.
    private suspend fun keptOf(
        task: String,
        first: String,
        messages: List<ChatMessage>,
        conclusion: String,
        looked: List<String>,
        isBrief: Boolean,
        room: Int,
        onText: suspend (String) -> Unit
    ): String {
        val lostOf = { answer: String ->
            if (isBrief) {
                AnswerFacts.notesLost(conclusion = conclusion, found = looked, answer = answer)
            } else {
                AnswerFacts.lost(
                    conclusion = conclusion,
                    found = looked,
                    answer = answer,
                    task = task
                )
            }
        }

        val lost = lostOf(first)
        if (lost.isEmpty()) return first

        val second = try {
            streamed(
                messages = messages + FoundAnswerPrompt.again(answer = first, lost = lost),
                room = room,
                onText = onText
            )
        } catch (_: LlmException) {
            null
        }

        if (second == null) {
            onText(first)
            return first
        }

        val isBetter =
            !AnswerPrompt.isNotFoundReply(text = second) && lostOf(second).size < lost.size

        if (!isBetter) onText(first)
        return if (isBetter) second else first
    }

    // The answer [messages] ask for, shown as it is written, as an answer from the notes always was; a failing model
    // throws its LlmException.
    private suspend fun streamed(
        messages: List<ChatMessage>,
        room: Int,
        onText: suspend (String) -> Unit
    ): String {
        val written = StringBuilder()

        llmEngine
            .generate(
                messages = messages,
                options = GenerationOptions(maxTokens = room, temperature = 0f)
            )
            .collect { piece ->
                written.append(piece)

                // The not found reply is said as one, never shown as it is written.
                val isShown = !AnswerPrompt.NOT_FOUND.startsWith(prefix = written.trim())
                if (isShown) onText(written.toString())
            }

        return written.toString()
    }

    /**
     * Whether what a turn [found] answers [task] at all, as [written] decides it before writing; a turn that looked
     * nothing up is not asked, and its [summary] stands.
     */
    suspend fun answers(
        task: String,
        found: List<String>,
        summary: String,
        memory: List<String>
    ): Boolean {
        val looked = found.filter { isResult(entry = it) }
        if (looked.isEmpty()) return true
        val backing = saidOf(memory = memory) + looked

        return heldOf(
            task = task,
            looked = looked,
            found = backing,
            summary = summary
        ) != Held.NOTHING
    }

    // How much of the task what was [looked] up holds: nothing when every search came back empty, else asked.
    private suspend fun heldOf(
        task: String,
        looked: List<String>,
        found: List<String>,
        summary: String
    ): Held? {
        val isEmptyHanded = looked.all {
            NOTHING in it
        }

        return if (isEmptyHanded) {
            Held.NOTHING
        } else {
            heldReader.of(task = task, found = found, conclusion = summary)
        }
    }

    private fun saidOf(memory: List<String>): List<String> = if (memory.isEmpty()) {
        emptyList()
    } else {
        listOf(
            "read \"Memory\" (what the person told the chat before, as true as the notes):\n" +
                memory.joinToString(separator = "\n") { "- $it" }
        )
    }

    companion object {
        private const val AGAIN = "("

        /** Said before a result kept aside and made again, which is then shown whole once more. */
        const val SHOWN_AGAIN = "(Made again: its result was kept aside, so here it is whole.)\n"

        // What the loop says in brackets is no result, but what the budget kept aside of the dropped results and a
        // result shown again are (the bug hunt of 2026-11-17: both began with "(" and were never answered from).
        private val KEPT = listOf(ContextBudget.RECALLED, SHOWN_AGAIN)

        /** Whether [entry] of what a turn found is something it looked up, not a line of the loop's own. */
        fun isResult(entry: String): Boolean {
            val isKept = KEPT.any { entry.startsWith(prefix = it) }
            return isKept || !entry.startsWith(prefix = AGAIN)
        }

        private const val NOTHING = "nothing found"
        private const val ANSWER_TOKENS = 700

        // A recipe with its page linked in every line was cut in its third step at 700 (the first batch's web 3).
        private const val WEB_ANSWER_TOKENS = 1_200
    }
}
