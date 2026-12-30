package app.notekea.feature.chat.domain.finish

import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.language.ReplyLines
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TaskPart
import app.notekea.feature.chat.domain.turn.TurnTask

internal class CountryQuestion(private val lines: ReplyLines) {
    suspend fun of(language: ReplyLanguage): AgentStep.Asked =
        AgentStep.Asked(lines.whichCountry(language), listOf(lines.anywhere(language)))

    suspend fun answeredIn(task: TurnTask): TaskPart.Answered? = answerIn(task)?.takeIf { it.answer !in it.options }

    suspend fun isAnywhere(task: TurnTask): Boolean = answerIn(task)?.let { it.answer in it.options } == true

    private suspend fun answerIn(task: TurnTask): TaskPart.Answered? {
        val buttons = ReplyLanguage.entries.map { listOf(lines.anywhere(it)) }

        return task.after
            .filterIsInstance<TaskPart.Answered>()
            .lastOrNull { it.options in buttons }
    }
}
