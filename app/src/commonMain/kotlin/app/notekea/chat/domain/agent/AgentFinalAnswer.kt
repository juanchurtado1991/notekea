package app.notekea.chat.domain.agent

import app.notekea.chat.domain.answer.SumsChecked
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.prompt.AnswerLinks
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.chat.domain.prompt.ToolTraces
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import kotlinx.coroutines.flow.toList

/**
 * The answer agent mode ends a question with, written from what its moves found and nothing else (the developer's
 * smoke of 2026-11-13): shaped with Markdown, and saying what the notes do not hold instead of filling it in.
 */
internal class AgentFinalAnswer(private val llmEngine: LlmEngine) {
    // The person's memory is true as the notes are ("my sister" is Rosa). An answer from the web has more room, as its
    // links take it. Of no note: its frame found none the task is about, and no tool worked a figure out.

    /**
     * The answer to [task] from [found], kept to its [conclusion]; the move's own [summary], never a held draft, when
     * it looked nothing up or the model fails. Of no note ([isOfNoNote]), one saying the notes lack it stands.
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
        short: String = ""
    ): String {
        // "(search … again: its result is above)" is no result.
        val looked = found.filter { isResult(entry = it) }
        if (looked.isEmpty()) return summary
        val found = saidOf(memory = memory) + looked
        val isBacked = backedOf(task = task, looked = looked, found = found, summary = conclusion)
        if (isBacked == false) return ""

        val messages = FoundAnswerPrompt.answer(
            task = task,
            found = found,
            conclusion = conclusion,
            language = language,
            short = short
        )

        val room = if (isFromWeb) WEB_ANSWER_TOKENS else ANSWER_TOKENS
        val written = streamed(messages = messages, room = room, onText = onText) ?: return summary

        // Said to answer, a reply written from it that says only what the notes lack is a slip, and the move's own
        // answer from the same results stands (never a held draft): "summarize all my book notes" read the five books
        // and answered each, then the answer written from them was NOT_FOUND (suite3 26, batch 17h), then "the notes
        // do not provide a summary of all book notes" (batch 18w). Not of a task no note is about: a trip "in April"
        // was told as the best time to visit, over the answer that said the notes lack it (fresh web 2, 2026-12-16).
        val isDenied = AnswerPrompt.saysOnlyLack(text = written)

        val isSlip =
            isBacked == true &&
                isDenied &&
                !isOfNoNote &&
                !AnswerPrompt.isNotFoundReply(text = summary) &&
                !AnswerPrompt.saysLack(text = summary)

        if (isSlip) onText(summary)
        val first = if (isSlip) summary else written

        // An answer asked short leaves facts out as asked.
        val isLeft = short.isNotEmpty() || AnswerPrompt.isNotFoundReply(text = first)

        val kept = if (isLeft) {
            first
        } else {
            keptOf(
                task = task,
                first = first,
                messages = messages,
                conclusion = if (isDenied && isOfNoNote) "" else conclusion,
                looked = looked,
                room = room,
                onText = onText
            )
        }

        // Sums written out are done again: a small model adds badly.
        val text = SumsChecked.corrected(text = kept)

        return AnswerLinks
            .kept(
                answer = ToolTraces.without(answer = text),
                known = (looked + task).joinToString(separator = "\n")
            )
            .ifEmpty { summary }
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
        room: Int,
        onText: suspend (String) -> Unit
    ): String {
        val lostOf = { answer: String ->
            AnswerFacts.lost(conclusion = conclusion, found = looked, answer = answer, task = task)
        }

        val lost = lostOf(first)
        if (lost.isEmpty()) return first

        val second = streamed(
            messages = messages + FoundAnswerPrompt.again(answer = first, lost = lost),
            room = room,
            onText = onText
        )

        if (second == null) {
            onText(first)
            return first
        }

        val isBetter =
            !AnswerPrompt.isNotFoundReply(text = second) && lostOf(second).size < lost.size

        if (!isBetter) onText(first)
        return if (isBetter) second else first
    }

    // The answer [messages] ask for, shown as it is written, as an answer from the notes always was; null when the
    // model fails.
    private suspend fun streamed(
        messages: List<ChatMessage>,
        room: Int,
        onText: suspend (String) -> Unit
    ): String? {
        val written = StringBuilder()

        try {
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
        } catch (_: LlmException) {
            return null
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
        return backedOf(task = task, looked = looked, found = backing, summary = summary) != false
    }

    // Whether anything [looked] up answers the task: not when every search came back empty; else asked as a yes or
    // no, never read from how the answer is worded (a "Lo siento, no encuentro…" of the model's own was taken for an
    // answer, and the web never offered: the web exams' first run, 2026-12-01). Null when the reply says neither.
    private suspend fun backedOf(
        task: String,
        looked: List<String>,
        found: List<String>,
        summary: String
    ): Boolean? {
        val isEmptyHanded = looked.all {
            NOTHING in it
        }

        if (isEmptyHanded) return false

        return answeredOf(task = task, found = found, conclusion = summary)
    }

    // A failed or unreadable reply is null, which leaves it to the answer, as before the question was asked.
    private suspend fun answeredOf(
        task: String,
        found: List<String>,
        conclusion: String
    ): Boolean? = try {
        val reply = llmEngine
            .generate(
                messages = FoundAnswerPrompt.answers(
                    task = task,
                    found = found,
                    conclusion = conclusion
                ),
                options = GenerationOptions(
                    maxTokens = ANSWERS_TOKENS,
                    temperature = 0f,
                    jsonSchema = FoundAnswerPrompt.ANSWERS_SCHEMA
                )
            )
            .toList()
            .joinToString(separator = "")

        when {
            NOT_ANSWERED.containsMatchIn(input = reply) -> false
            ANSWERED.containsMatchIn(input = reply) -> true
            else -> null
        }
    } catch (_: LlmException) {
        null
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
        private const val ANSWERS_TOKENS = 16
        private val NOT_ANSWERED = Regex(pattern = "\"answers\"\\s*:\\s*false")
        private val ANSWERED = Regex(pattern = "\"answers\"\\s*:\\s*true")
    }
}
