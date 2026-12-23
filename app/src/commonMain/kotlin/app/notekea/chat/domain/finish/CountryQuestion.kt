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

    /** What the person typed to it in [task], after the question; null when it was not asked, or its button taken. */
    suspend fun answeredIn(task: TurnTask): String? = answerIn(task)
        ?.takeIf { it.answer !in it.options }
        ?.let { "${it.question} ${it.answer}" }

    /** Whether the person took its button in [task], to search with no country. */
    suspend fun isAnywhere(task: TurnTask): Boolean = answerIn(task)?.let { it.answer in it.options } == true

    // Known by its button, in whichever language it was asked.
    private suspend fun answerIn(task: TurnTask): TaskPart.Answered? {
        val buttons = (listOf<ReplyLanguage?>(null) + ReplyLanguage.entries).map { listOf(lines.anywhere(it)) }

        return task.after
            .filterIsInstance<TaskPart.Answered>()
            .lastOrNull { it.options in buttons }
    }
}
