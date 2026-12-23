package app.notekea.chat.domain.finish

import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.chat.domain.turn.TurnTask

/** The question of which country a shop is searched in, with a button to search with none. */
internal class CountryQuestion(private val lines: ReplyLines) {
    suspend fun of(language: ReplyLanguage?): AgentStep.Asked =
        AgentStep.Asked(lines.whichCountry(language), listOf(lines.anywhere(language)))

    /** What the person answered to it in [task], the button or their own words; null when it was not asked. */
    suspend fun answeredIn(task: TurnTask): String? {
        // Known by its button, in whichever language it was asked.
        val buttons = (listOf<ReplyLanguage?>(null) + ReplyLanguage.entries).map { listOf(lines.anywhere(it)) }

        return task.after
            .filterIsInstance<TaskPart.Answered>()
            .lastOrNull { it.options in buttons }
            ?.answer
    }
}
