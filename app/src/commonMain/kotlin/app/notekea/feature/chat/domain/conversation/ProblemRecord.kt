package app.notekea.feature.chat.domain.conversation

import app.notekea.feature.chat.domain.actions.ActionProblem

/**
 * Why a change was not done, as the next turn's record says it. A refused trash keeps the words the model has always
 * read: others would need measuring.
 */
internal object ProblemRecord {
    private const val BROKEN = "something in the app broke, and nothing was changed"

    private const val IN_TRASH = " (now in the trash)"

    fun of(problem: ActionProblem): String = when (problem) {
        ActionProblem.Broken -> BROKEN
        is ActionProblem.PartStayed -> (problem.changed + problem.trashed.map { "$it$IN_TRASH" }).joinToString("; ")
        is ActionProblem.PropertyChanged -> "${problem.property} of \"${problem.name}\" changed after the card was made"
        is ActionProblem.NotTrashed -> ActionProblem.UnknownNote(problem.name).toString()
        else -> problem.toString()
    }
}
