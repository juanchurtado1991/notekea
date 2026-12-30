package app.notekea.chat.eval

import app.notekea.feature.chat.domain.sources.SourceTrust
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TaskChoice
import app.notekea.feature.chat.domain.turn.TurnTask

/**
 * The person of a web task, played by the run: on a "not found" to their task they click Search the web, and on the
 * sources found they tick the trusted ones and the first new ones. Up to three turns a task.
 */
internal object WebPerson {
    /** The turns of [task], each [run] by the loop on what the person asked, until they stop. */
    suspend fun turnsOf(
        task: String,
        run: suspend (asked: TurnTask) -> List<AgentStep>
    ): List<WebEvalResult.Turn> {
        val turns = mutableListOf<WebEvalResult.Turn>()
        val first = TurnTask(task)
        var asked: TurnTask? = first

        while (asked != null && turns.size < MOST_TURNS) {
            val steps = run(asked)
            turns += WebEvalResult.Turn(asked.text, steps)

            asked = nextOf(
                first,
                asked,
                steps.last()
            )
        }

        return turns
    }

    /** What the person asks after [end], the end of the turn that [asked] began; null: they stop there. */
    private fun nextOf(task: TurnTask, asked: TurnTask, end: AgentStep): TurnTask? = when {
        end is AgentStep.Finished &&
            WordedNotFound.isNotFound(end.summary) &&
            asked == task -> {
            if (SPANISH.containsMatchIn(task.said)) {
                TurnTask("Busca en internet: ${task.said}", choice = TaskChoice.Web)
            } else {
                task.searched()
            }
        }

        end is AgentStep.SourcesFound -> {
            val trusted = end.sources.filter { it.trust == SourceTrust.Trust.TRUSTED }

            val new = end
                .sources
                .filter { it.trust == SourceTrust.Trust.NEW }
                .take(NEW_TICKED)

            asked.copy(pages = (trusted + new).map { it.result.url })
        }

        else -> {
            null
        }
    }

    private const val MOST_TURNS = 3
    private const val NEW_TICKED = 3
    private val SPANISH = Regex("[¿¡ñáéíóú]|\\b(dónde|qué|cuál|cuánto|busca|investiga|haz|guarda)\\b")
}
