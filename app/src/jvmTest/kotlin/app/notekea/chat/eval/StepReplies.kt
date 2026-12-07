package app.notekea.chat.eval

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What the app answered the loop's call before, read from the next step's prompt: the end of its "Results so far"
 * that the step before did not have. The probe writes it in the report, to tell why the model went on.
 */
class StepReplies {
    // The results the last step was given.
    private var seen = ""

    fun next(messages: List<ChatMessage>): String? {
        val prompt = messages.lastOrNull { it.role == ChatRole.USER }?.text.orEmpty()

        // A call that is no loop step (a note's text written, cards made) leaves the steps' results as they were.
        if (RESULTS !in prompt) return null

        val results = prompt
            .substringAfter(delimiter = RESULTS)
            .substringBefore(delimiter = STEPS_LEFT)
            .takeIf { it != NOTHING_YET }
            .orEmpty()

        val isLonger = results.startsWith(prefix = seen) && results.length > seen.length

        val reply = results
            .drop(n = seen.length)
            .trim()
            .take(n = MOST_CHARACTERS)

        seen = results

        return reply.takeIf { isLonger }
    }

    private companion object {
        const val MOST_CHARACTERS = 400
        const val RESULTS = "Results so far:\n"
        const val STEPS_LEFT = "\n\nSteps left:"
        const val NOTHING_YET = "Nothing yet."
    }
}
