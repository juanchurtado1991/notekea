package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.shell.data.chat.RewritesFirst
import kotlin.test.Test
import kotlin.test.assertEquals

/** A plan's rewrites go first, on the note where it is before the plan, but for a note the plan itself makes. */
class RewritesFirstTest {
    private val ideas = RelativePath("Ideas.md")
    private val archived = RelativePath("Archive/Ideas.md")
    private val move = ActionStep(ActionKind.MOVE, listOf(ideas), target = RelativePath("Archive"))
    private val make = ActionStep(ActionKind.CREATE_NOTE, title = "Ideas")

    private fun rewrite(note: RelativePath) = ActionStep(ActionKind.REWRITE_NOTE, listOf(note))

    private fun ordered(vararg steps: ActionStep) = RewritesFirst.ordered(steps.toList(), listOf(entry(ideas.value)))

    @Test
    fun `a rewrite of a note moved goes before the move, where the note was`() {
        assertEquals(listOf(rewrite(ideas), move), ordered(move, rewrite(archived)))
    }

    @Test
    fun `a rewrite of the note made in its place stays after it is made`() {
        assertEquals(
            listOf(rewrite(ideas), move, make, rewrite(ideas)),
            ordered(move, make, rewrite(ideas), rewrite(archived))
        )
    }
}
