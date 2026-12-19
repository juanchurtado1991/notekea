package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The review of 2026-12-07: a link to a note whose writing was left out would point at nothing. */
class OrphanStepsTest {
    private val summary = RelativePath(value = "Summary.md")
    private val home = RelativePath(value = "Home.md")

    private val linked = ActionStep(kind = ActionKind.APPEND_TEXT, notes = listOf(summary))

    @Test
    fun `a change of a note no one has nor writes is an orphan, of one written or held it is not`() {
        val written = ActionStep(
            kind = ActionKind.WRITE_FROM_NOTES,
            content = listOf(NoteDraft(path = summary, text = "# Summary"))
        )

        val vault = listOf(entry(path = home.value))
        val held = listOf(entry(path = summary.value))

        assertEquals(
            expected = listOf(true, false, false),
            actual = listOf(
                OrphanSteps.isOrphan(step = linked, notes = vault, composed = emptyList()),
                OrphanSteps.isOrphan(step = linked, notes = vault, composed = listOf(written)),
                OrphanSteps.isOrphan(step = linked, notes = held, composed = emptyList())
            )
        )
    }
}
