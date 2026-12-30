package app.notekea.feature.chat.domain.conversation

import app.notekea.feature.chat.domain.actions.ActionProblem

/** Why a change was not done, as the next turn's record says it. */
internal object ProblemRecord {
    private const val BROKEN = "something in the app broke, and nothing was changed"

    fun of(problem: ActionProblem): String = when (problem) {
        ActionProblem.Broken -> BROKEN
        is ActionProblem.PartStayed -> problem.names.joinToString("; ")
        is ActionProblem.PropertyChanged -> "${problem.property} of \"${problem.name}\" changed after the card was made"
        else -> problem.toString()
    }
}
