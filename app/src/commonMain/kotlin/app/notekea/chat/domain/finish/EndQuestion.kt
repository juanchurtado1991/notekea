package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.LineMatch
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.guards.WhichOpen
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.notes.domain.RelativePath

/**
 * What the code asks the person: which note or entry, at a turn's end or before it, and in what country, in place of a
 * search for where to buy.
 */
internal class EndQuestion(
    private val replyLines: ReplyLines?,
    private val openOf: suspend (state: TurnState, rewrites: List<ActionStep>) -> WhichOpen?
) {
    private val countryQuestion = replyLines?.let { CountryQuestion(it) }

    /** What the code asks when the words of [task] fit several notes or entries: which one of [frame]'s options. */
    suspend fun askedOf(frame: TaskFrame, task: TurnTask, language: String?): AgentStep.Asked = AgentStep.Asked(
        whichOne(frame.isCut, language),
        frame.options,
        frame.rememberingOf(task.own),
        frame.choices
    )

    /**
     * What the code asks in place of [call], a search for where to buy with no country known: its shops would be of
     * any country. It is asked again when what the person typed says none. Null for any other call, or once they took
     * its button to search anywhere.
     */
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

    /** The code's own question in place of the one [call] asks, when that one is of which note or entry; else null. */
    suspend fun inPlaceOf(call: ToolCall, state: TurnState): AgentStep? =
        if (asksOther(call, state)) null else whichOf(state, isAsking = true)

    /** The question [call] asks, its options shown as the person knows them. */
    fun askedBy(call: ToolCall, state: TurnState): AgentStep.Asked {
        val offered = AskUserTool.optionsOf(call).map { optionOf(it, state) }

        val notes = state.frame
            ?.labels
            .orEmpty()
            .entries
            .associate { (note, label) -> label to Chosen(note) }

        // A note the frame did not show is told by its path, with its folder: a name alone may be of something else, as
        // "Travel" is of a category and of a note at the vault's root.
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

    /**
     * The question between what is open that the end of the turn cannot settle, or that the model [isAsking] about;
     * null when it needs none. What a note written again changes is known by its [rewrites].
     */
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

    // Whether [call] offers the person to choose something else than which note or entry: "today or next month?". With
    // nothing to choose from it may well ask which, and that is the code's to ask, with what there is.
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

    // Those of [options] that are lines the model was told to ask about, with what each stands for.
    private fun linesOf(options: List<String>, state: TurnState): Map<String, Chosen> {
        val offered = state.turn.work.offered
        val lines = offered.mapNotNull { chosen -> chosen.entry?.let { it to chosen } }

        return options
            .mapNotNull { option ->
                val line = LinePlace.copied(lines, option) { it.first }.singleOrNull()
                line?.let { option to it.second }
            }.toMap()
    }

    // An option that names a note shown to choose, as it was shown: the model copies the paths alone, and
    // Personal/Mantenimiento tells no one it is the van's.
    private fun optionOf(option: String, state: TurnState): String {
        val path = state.turn.noteNamed(option) ?: return option
        return state.frame?.labels?.get(path) ?: option
    }
}
