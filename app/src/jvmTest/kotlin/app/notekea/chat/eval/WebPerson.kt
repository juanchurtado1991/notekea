package app.notekea.chat.eval

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.core.web.domain.SourceTrust

/**
 * The person of a web task, played by the run: on a "not found" to their task they click Search the web, and on the
 * sources found they tick the trusted ones and the first new ones. Up to three turns a task.
 */
internal object WebPerson {
    /** The turns of [task], each [run] by the loop on what the person asked, until they stop. */
    suspend fun turnsOf(
        task: String,
        run: suspend (asked: String) -> List<AgentStep>
    ): List<WebEvalResult.Turn> {
        val turns = mutableListOf<WebEvalResult.Turn>()
        var asked: String? = task

        while (asked != null && turns.size < MOST_TURNS) {
            val steps = run(asked)
            turns += WebEvalResult.Turn(asked = asked, steps = steps)

            asked = nextOf(
                task = task,
                asked = asked,
                end = steps.last()
            )
        }

        return turns
    }

    /** What the person asks after [end], the end of the turn that [asked] began; null: they stop there. */
    private fun nextOf(task: String, asked: String, end: AgentStep): String? = when {
        end is AgentStep.Finished &&
            AnswerPrompt.isNotFound(text = end.summary) &&
            asked == task -> {
            if (SPANISH.containsMatchIn(input = task)) {
                "Busca en internet: $task"
            } else {
                "Search the web: $task"
            }
        }

        end is AgentStep.SourcesFound -> {
            val trusted = end.sources.filter { it.trust == SourceTrust.Trust.TRUSTED }

            val new = end
                .sources
                .filter { it.trust == SourceTrust.Trust.NEW }
                .take(n = NEW_TICKED)

            "$asked\n\n${(trusted + new).joinToString(separator = "\n") { it.result.url }}"
        }

        else -> {
            null
        }
    }

    private const val MOST_TURNS = 3
    private const val NEW_TICKED = 3
    private val SPANISH =
        Regex(pattern = "[¿¡ñáéíóú]|\\b(dónde|qué|cuál|cuánto|busca|investiga|haz|guarda)\\b")
}
