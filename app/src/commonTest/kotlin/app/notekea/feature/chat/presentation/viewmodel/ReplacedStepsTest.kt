package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.writing.NoteDraft
import app.notekea.feature.chat.domain.turn.AgentStep
import kotlin.test.Test
import kotlin.test.assertEquals

class ReplacedStepsTest {
    private fun goneFrom(waiting: ActionStep, vararg steps: ActionStep): List<ActionStep> =
        goneFrom(listOf(waiting), *steps)

    private fun goneFrom(waiting: List<ActionStep>, vararg steps: ActionStep): List<ActionStep> {
        val card = ReplacedCard.of(AgentStep.Proposed(steps.toList(), ""), waiting) as AgentStep.Proposed
        return card.leftOut.map { (it as ActionProblem.NotCarried).step }
    }

    @Test
    fun `the same task or line under another heading is another change`() {
        val gone = listOf(ActionKind.COMPLETE_TASK, ActionKind.REMOVE_LINE).map { kind ->
            fun at(section: String) = ActionStep(kind, listOf(ANA), text = "Call", line = "Call", section = section)
            goneFrom(at("Home"), at("Work")).map { it.section } to goneFrom(at("Home"), at("Work"), at("Home"))
        }

        assertEquals(List(2) { listOf<String?>("Home") to emptyList<ActionStep>() }, gone)
    }

    @Test
    fun `another way to write a note again is said, and the same one is not, whatever came out of it`() {
        fun rewrite(text: String, written: String) = ActionStep(
            ActionKind.REWRITE_NOTE,
            listOf(ANA),
            text = text,
            line = "# Ana\n",
            content = listOf(NoteDraft(ANA, written)),
            gone = listOf(written)
        )

        val waiting = rewrite("shorter", "A")

        assertEquals(
            listOf(listOf(waiting), emptyList()),
            listOf(goneFrom(waiting, rewrite("in a table", "B")), goneFrom(waiting, rewrite("shorter", "B")))
        )
    }

    @Test
    fun `of a change to several notes only those the new card lacks are said, however its steps are split`() {
        fun tagged(notes: List<RelativePath>) = ActionStep(ActionKind.ADD_TAG, notes, tag = "late")

        assertEquals(
            listOf(listOf(BEN), emptyList()),
            listOf(
                goneFrom(tagged(listOf(ANA, BEN)), tagged(listOf(ANA))),
                goneFrom(tagged(listOf(ANA, BEN)), tagged(listOf(BEN)), tagged(listOf(ANA)))
            ).map { gone -> gone.flatMap { it.notes } }
        )
    }

    @Test
    fun `a new note is the same whatever the chat wrote in it, but not with other text of the person`() {
        fun plan(text: String, isGiven: Boolean) = ActionStep(
            ActionKind.CREATE_NOTE,
            title = "Plan",
            content = listOf(NoteDraft(RelativePath("Plan.md"), text)),
            isGiven = isGiven
        )

        assertEquals(
            listOf(0, 1),
            listOf(false, true).map { isGiven -> goneFrom(plan("A", isGiven), plan("B", isGiven)).size }
        )
    }

    @Test
    fun `a change the new card holds is not said, though its note or its folder is named or placed anew there`() {
        val inbox = RelativePath("Inbox")
        val books = RelativePath("Books")
        val renamed = ActionStep(ActionKind.RENAME, listOf(ANA), title = "Eva")
        val moved = ActionStep(ActionKind.MOVE, listOf(ANA), target = books)
        val folder = ActionStep(ActionKind.RENAME, folder = inbox, title = "In")

        fun tagged(note: String) = ActionStep(ActionKind.ADD_TAG, listOf(RelativePath(note)), tag = "late")

        fun linked(target: String) = ActionStep(ActionKind.LINK_NOTES, listOf(BEN), target = RelativePath(target))

        fun plan(place: RelativePath) = ActionStep(
            ActionKind.CREATE_NOTE,
            folder = place,
            title = "Plan",
            content = listOf(NoteDraft(place.child("Plan.md"), "Mine")),
            isGiven = true
        )

        val gone = listOf(
            goneFrom(tagged("Ana.md"), renamed, tagged("Eva.md")),
            goneFrom(tagged("Ana.md"), moved, tagged("Books/Ana.md")),
            goneFrom(linked("Ana.md"), renamed, linked("Eva.md")),
            goneFrom(plan(inbox), folder, plan(RelativePath("In"))),
            goneFrom(listOf(renamed, tagged("Eva.md")), tagged("Ana.md"), renamed)
        )

        assertEquals(List(5) { emptyList() }, gone)
    }

    @Test
    fun `a change to a note is not held by the same one to another made in its place`() {
        val tagged = ActionStep(ActionKind.ADD_TAG, listOf(ANA), tag = "late")
        val renamed = ActionStep(ActionKind.RENAME, listOf(ANA), title = "Eva")

        val made = ActionStep(ActionKind.CREATE_NOTE, title = "Ana", content = listOf(NoteDraft(ANA, "New")))

        assertEquals(listOf(tagged), goneFrom(tagged, renamed, made, tagged))
    }

    @Test
    fun `the pages of a site the new card does not clip are said, whatever their text`() {
        fun clip(text: String, vararg names: String) = ActionStep(
            ActionKind.CLIP_URL,
            url = "https://a.org",
            content = names.map { NoteDraft(RelativePath("Clips/$it.md"), text) }
        )

        val gone = listOf(
            goneFrom(clip("A", "One", "Two", "Three"), clip("B", "One")),
            goneFrom(clip("A", "One"), clip("B", "One", "Two"))
        ).map { steps -> steps.flatMap { it.content }.map { it.path.nameWithoutExtension } }

        assertEquals(listOf(listOf("Two", "Three"), emptyList()), gone)
    }

    private companion object {
        val ANA = RelativePath("Ana.md")
        val BEN = RelativePath("Ben.md")
    }
}
