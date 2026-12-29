package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the person chose goes on being the same thing, whatever the changes made since did to it. */
class ChosenTest {
    private val log = RelativePath("Clinic/Log.md")
    private val visit = Chosen(log, FrameEntry("- [ ] 12/09 Samuel", "December"))

    private fun changed(from: String, to: String) =
        ActionStep(ActionKind.CHANGE_LINE, listOf(log), line = from, text = to)

    @Test
    fun `it follows its line through a second and a third change, and its note where it is moved`() {
        val steps = listOf(
            changed("- [ ] 12/09 Samuel", "12/11 Samuel"),
            ActionStep(ActionKind.MOVE, listOf(log), target = RelativePath("Archive")),
            changed("- [ ] 12/11 Samuel", "12/12 Samuel").copy(notes = listOf(RelativePath("Archive/Log.md"))),
            ActionStep(ActionKind.COMPLETE_TASK, listOf(RelativePath("Archive/Log.md")), text = "12/12 Samuel")
        )

        assertEquals(
            Chosen(RelativePath("Archive/Log.md"), FrameEntry("- [x] 12/12 Samuel", "December")),
            visit.after(steps)
        )
    }

    @Test
    fun `what was offered and answered in words is known again once it is changed`() {
        val task = TurnTask("move Samuel").answered("Which?", "his visit", listOf("12/09"), offered = listOf(visit))
        val done = listOf(changed("- [ ] 12/09 Samuel", "12/11 Samuel"))

        assertEquals(
            listOf(false, true),
            listOf(visit, visit.after(done)).map { task.changedBy(done).isAnswered(listOf(it)) }
        )
    }

    @Test
    fun `it goes on under its heading renamed, a heading above that one too`() {
        val nested = Chosen(log, FrameEntry("- [ ] 12/09 Samuel", "2026 › December › Visits"))

        assertEquals(
            listOf("Dezember", "2026 › Dezember › Visits", "December"),
            listOf(
                visit.after(listOf(changed("# December", "# Dezember"))),
                nested.after(listOf(changed("## December", "Dezember").copy(section = "2026 › December"))),
                visit.after(listOf(changed("# November", "# Oktober")))
            ).map { it.entry?.section }
        )
    }

    @Test
    fun `a change of the same line elsewhere is none of it, and one taken out leaves the note`() {
        val same = changed("- [ ] 12/09 Samuel", "12/11 Samuel")
        val elsewhere = listOf(same.copy(section = "November"), same.copy(notes = listOf(RelativePath("Vet/Log.md"))))
        val removed = ActionStep(ActionKind.REMOVE_LINE, listOf(log), line = "- [ ] 12/09 Samuel")

        assertEquals(
            listOf(visit, Chosen(log)),
            listOf(visit.after(elsewhere), visit.after(listOf(removed)))
        )
    }
}
