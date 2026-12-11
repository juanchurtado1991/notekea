package app.notekea.chat.domain.agent

import app.notekea.chat.domain.answer.SumsChecked
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.prompt.AnswerLinks
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import kotlinx.coroutines.flow.toList

/**
 * The answer agent mode ends a question with, written from what its moves found and nothing else (the developer's
 * smoke of 2026-11-13): shaped with Markdown, and saying what the notes do not hold instead of filling it in.
 */
internal class AgentFinalAnswer(private val llmEngine: LlmEngine) {
    /**
     * The answer to [task] from [found]; the move's own [summary] when it looked nothing up or the model fails. What
     * the person's [memory] says is true as the notes are: "my sister" is Rosa Quesada, so her phone is the sister's
     * (the loop's seventh run answered that no note says who Rosa is).
     */
    suspend fun written(
        task: String,
        found: List<String>,
        summary: String,
        memory: List<String>,
        onText: suspend (String) -> Unit,
        language: String? = null
    ): WrittenAnswer {
        // "(search … again: its result is above)" is no result.
        val looked = found.filter { isResult(entry = it) }
        if (looked.isEmpty()) return WrittenAnswer(text = summary)
        val found = saidOf(memory = memory) + looked
        val covered = coveredOf(task = task, looked = looked, found = found, summary = summary)
        if (covered == Covered.NONE) return WrittenAnswer(text = "")
        val isWhole = covered == Covered.WHOLE

        // Shown as it is written, as an answer from the notes always was.
        val written = StringBuilder()

        try {
            llmEngine
                .generate(
                    messages = FoundAnswerPrompt.answer(
                        task = task,
                        found = found,
                        conclusion = summary,
                        language = language
                    ),
                    options = GenerationOptions(maxTokens = ANSWER_TOKENS, temperature = 0f)
                )
                .collect { piece ->
                    written.append(piece)

                    // The not found reply is said as one, never shown as it is written.
                    val isShown = !AnswerPrompt.NOT_FOUND.startsWith(prefix = written.trim())
                    if (isShown) onText(written.toString())
                }
        } catch (_: LlmException) {
            return WrittenAnswer(text = summary, isWhole = isWhole)
        }

        // Sums written out are done again: a small model adds badly.
        val text = SumsChecked.corrected(text = written.toString())

        val kept = AnswerLinks
            .kept(
                answer = text,
                known = (looked + task).joinToString(separator = "\n")
            )
            .ifEmpty { summary }

        return WrittenAnswer(text = kept, isWhole = isWhole)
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
        val covered = coveredOf(task = task, looked = looked, found = backing, summary = summary)
        return covered != Covered.NONE
    }

    // How much of the task what was [looked] up answers: none when every search came back empty; else asked, never
    // read from how the answer is worded (a "Lo siento, no encuentro…" of the model's own was taken for an answer,
    // and the web never offered: the web exams' first run, 2026-12-01).
    private suspend fun coveredOf(
        task: String,
        looked: List<String>,
        found: List<String>,
        summary: String
    ): Covered {
        val isEmptyHanded = looked.all {
            NOTHING in it
        }

        if (isEmptyHanded) return Covered.NONE
        return answeredOf(task = task, found = found, conclusion = summary)
    }

    // A failed or unreadable reply leaves it to the answer, in part, as before the question was asked.
    private suspend fun answeredOf(
        task: String,
        found: List<String>,
        conclusion: String
    ): Covered = try {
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
            NOT_ANSWERED.containsMatchIn(input = reply) -> Covered.NONE
            WHOLE.containsMatchIn(input = reply) -> Covered.WHOLE
            else -> Covered.PART
        }
    } catch (_: LlmException) {
        Covered.PART
    }

    private fun saidOf(memory: List<String>): List<String> = if (memory.isEmpty()) {
        emptyList()
    } else {
        listOf(
            "The person's memory, what they told the chat before, as true as the notes:\n" +
                memory.joinToString(separator = "\n") { "- $it" }
        )
    }

    private enum class Covered { WHOLE, PART, NONE }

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
        private const val ANSWERS_TOKENS = 16
        private val NOT_ANSWERED = Regex(pattern = "\"answers\"\\s*:\\s*(false|\"none\")")
        private val WHOLE = Regex(pattern = "\"answers\"\\s*:\\s*\"whole\"")
    }
}
