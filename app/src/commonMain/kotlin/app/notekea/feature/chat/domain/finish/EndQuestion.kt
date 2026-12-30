package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.LineMatch
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.guards.WhichOpen
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.language.ReplyLines
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.AskUserTool
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.writing.LinePlace

internal class EndQuestion(
    private val replyLines: ReplyLines?,
    private val openOf: suspend (state: TurnState, rewrites: List<ActionStep>) -> WhichOpen?
) {
    private val countryQuestion = replyLines?.let { CountryQuestion(it) }

    suspend fun askedOf(frame: TaskFrame, task: TurnTask, language: String?): AgentStep.Asked = AgentStep.Asked(
        whichOne(frame.isCut, language),
        frame.options,
        frame.rememberingOf(task.own),
        frame.choices
    )

    suspend fun countryAskedOf(call: ToolCall, state: TurnState): AgentStep.Asked? {
        val question = countryQuestion ?: return null
        val query = WebSearchTool.writtenIn(call)

        val isUnplaced =
            call.name == WebSearchTool.NAME &&
                state.turn.country(query) == null &&
                !question.isAnywhere(state.task)

        val isLeft = isUnplaced && WebSearchTool.isBuying(query, state.turn)
        return if (isLeft) question.of(ReplyLanguage.named(state.context.language)) else null
    }

    suspend fun inPlaceOf(call: ToolCall, state: TurnState): AgentStep? =
        if (asksOther(call, state)) null else whichOf(state, isAsking = true)

    fun askedBy(call: ToolCall, state: TurnState): AgentStep.Asked {
        val offered = AskUserTool.optionsOf(call).map { optionOf(it, state) }

        val notes = state.frame
            ?.labels
            .orEmpty()
            .entries
            .associate { (note, label) -> label to Chosen(note) }

        val paths = offered.filter { RelativePath.SEPARATOR in it }.mapNotNull { option ->
            val note = state.turn.noteNamed(option)?.takeIf { it.bare() == option }
            note?.let { option to Chosen(it) }
        }

        return AgentStep.Asked(
            call.text(AskUserTool.QUESTION),
            offered,
            choices = notes.filterKeys { it in offered } + paths + linesOf(offered, state)
        )
    }

    suspend fun whichOf(
        state: TurnState,
        isAsking: Boolean = false,
        rewrites: List<ActionStep> = emptyList()
    ): AgentStep? {
        val frame = state.frame
        val language = state.context.language
        val which = openOf(state, rewrites)

        return when {
            which != null -> {
                val question = whichOne(which.isCut, language)
                AgentStep.Asked(question, which.choices.keys.toList(), choices = which.choices)
            }

            isAsking && frame != null && frame.isOpen && !frame.isAsked -> {
                askedOf(frame, state.task, language)
            }

            else -> {
                null
            }
        }
    }

    private suspend fun whichOne(isCut: Boolean, language: String?): String =
        replyLines?.whichOne(ReplyLanguage.named(language), isCut).orEmpty()

    private fun asksOther(call: ToolCall, state: TurnState): Boolean {
        val entries = state.frame
            ?.openEntries
            .orEmpty()
            .map { it.line }

        val notes = state.frame?.openNotes.orEmpty()
        val options = AskUserTool.optionsOf(call)

        return options.isNotEmpty() &&
            options.all { LineMatch.of(entries, it) == LineMatch.None && state.turn.noteNamed(it) !in notes }
    }

    private fun linesOf(options: List<String>, state: TurnState): Map<String, Chosen> {
        val offered = state.turn.work.offered
        val lines = offered.mapNotNull { chosen -> chosen.entry?.let { it to chosen } }

        return options
            .mapNotNull { option ->
                val line = LinePlace.copied(lines, option) { it.first }.singleOrNull()
                line?.let { option to it.second }
            }.toMap()
    }

    private fun optionOf(option: String, state: TurnState): String {
        val path = state.turn.noteNamed(option) ?: return option
        return state.frame?.labels?.get(path) ?: option
    }
}
