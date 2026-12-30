package app.notekea.feature.chat.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.conversation.TurnRecord
import kotlin.test.Test
import kotlin.test.assertEquals

class FailedChangeRecordTest {
    private fun recordOf(problem: ActionProblem): String? {
        val turn = ChatTurn("tag Dune", ChatScope.VAULT, TurnOutcome.ACTED, emptyList(), null)
        val step = ActionStep(ActionKind.ADD_TAG, listOf(RelativePath("Dune.md")), tag = "scifi")
        val action = ChatAction(ActionStatus.FAILED, steps = listOf(step), problem = problem)

        return TurnRecord.of(ChatEntry.of(turn, 1).copy(action = action).toTurn())?.substringAfter("nothing up. ")
    }

    @Test
    fun `the next turn reads in words how a change ended`() {
        assertEquals(
            listOf(
                "It was not done: something in the app broke, and nothing was changed. No note was written or changed.",
                "It was not done: rating of \"Dune\" changed after the card was made. No note was written or changed.",
                "It was not done: \"Dune.md\" could not be put in the trash. No note was written or changed.",
                "It was not finished, and part of it stayed done, in: Dune; Home (now in the trash).",
                "It was done, then the person undid it, but not all of it could be undone."
            ),
            listOf(
                ActionProblem.Broken,
                ActionProblem.PropertyChanged("Dune", "rating"),
                ActionProblem.NotTrashed("Dune.md"),
                ActionProblem.PartStayed(listOf("Dune"), listOf("Home"), ActionProblem.Broken),
                ActionProblem.CannotUndo
            ).map(::recordOf)
        )
    }

    @Test
    fun `no problem is told by an inner name of the app`() {
        assertEquals(
            listOf(
                "It was not done: \"Plan\" could not be saved. No note was written or changed.",
                "It was not done: a note \"Work/Plan\" is already there. No note was written or changed.",
                "It was not done: the page https://a.org could not be read (too slow). No note was written or changed.",
                "It was not done: the AI model stopped before it was done. No note was written or changed."
            ),
            listOf(
                ActionProblem.NotWritten("Plan"),
                ActionProblem.Exists(RelativePath("Work/Plan.md")),
                ActionProblem.PageFailed(PageProblem.TOO_SLOW, "https://a.org"),
                ActionProblem.Failed(ChatError.Search)
            ).map(::recordOf)
        )
    }
}
