package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** A link to a note whose writing was left out would point at nothing. */
class OrphanStepsTest {
    private val summary = RelativePath("Summary.md")
    private val home = RelativePath("Home.md")

    private val linked = ActionStep(ActionKind.APPEND_TEXT, listOf(summary))

    @Test
    fun `a change of a note no one has nor writes is an orphan, of one written or held it is not`() {
        val written = ActionStep(
            ActionKind.WRITE_FROM_NOTES,
            content = listOf(NoteDraft(summary, "# Summary"))
        )

        val vault = listOf(entry(home.value))
        val held = listOf(entry(summary.value))

        assertEquals(
            listOf(true, false, false),
            listOf(
                OrphanSteps.isOrphan(linked, vault, emptyList()),
                OrphanSteps.isOrphan(linked, vault, listOf(written)),
                OrphanSteps.isOrphan(linked, held, emptyList())
            )
        )
    }

    @Test
    fun `a change of a note moved or renamed before it, the vault's or one written, is no orphan`() {
        val archive = RelativePath("Archive")
        val written = ActionStep(ActionKind.WRITE_FROM_NOTES, content = listOf(NoteDraft(summary, "# Summary")))
        val moved = listOf(home, summary).map { ActionStep(ActionKind.MOVE, listOf(it), target = archive) }
        val renamed = ActionStep(ActionKind.RENAME, listOf(archive.child(home.name)), title = "Start")
        val composed = listOf(written) + moved + renamed

        val orphans = listOf("Archive/Start.md", "Archive/Summary.md", "Archive/Other.md").map {
            val tagged = ActionStep(ActionKind.ADD_TAG, listOf(RelativePath(it)))
            OrphanSteps.isOrphan(tagged, listOf(entry(home.value)), composed)
        }

        assertEquals(listOf(false, false, true), orphans)
    }

    @Test
    fun `a link to a note no one has nor writes is an orphan, one to a chart is not known to be`() {
        val vault = listOf(entry(home.value))
        val made = ActionStep(ActionKind.CREATE_NOTE, title = "Summary")

        fun linkTo(target: RelativePath) = ActionStep(ActionKind.LINK_NOTES, listOf(home), target = target)

        assertEquals(
            listOf(true, false, false),
            listOf(
                OrphanSteps.isOrphan(linkTo(summary), vault, emptyList()),
                OrphanSteps.isOrphan(linkTo(summary), vault, listOf(made)),
                OrphanSteps.isOrphan(linkTo(RelativePath("Charts/Plan.canvas")), vault, emptyList())
            )
        )
    }

    @Test
    fun `a line remembered or forgotten is no orphan, the memory being no note of the turn's`() {
        val steps = listOf(ActionKind.REMEMBER, ActionKind.FORGET).map {
            ActionStep(it, listOf(VaultGuide.MEMORY), text = "I like tea")
        }

        assertEquals(
            listOf(false, false),
            steps.map { OrphanSteps.isOrphan(it, listOf(entry(home.value)), emptyList()) }
        )
    }
}
