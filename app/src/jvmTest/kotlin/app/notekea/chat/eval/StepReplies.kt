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

        val results = prompt
            .substringAfter(delimiter = RESULTS, missingDelimiterValue = "")
            .substringBefore(delimiter = STEPS_LEFT)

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
    }
}
