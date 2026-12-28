package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * A note from a template has the template's text on its card, filled in as Do it fills it; one that cannot be read makes
 * no card (the review of 2026-12-28: it was not shown, and a note with its title alone was said done).
 */
class TemplateDraftTest {
    private val store = FakeNoteContentStore()

    private val compose = ComposeNotesUseCase(
        FakeLlmEngine(),
        NoteTextCache(store),
        GhostTextNotesReader(),
        fillTemplate = FillTemplateUseCase(
            FakeVaultSettingsReader(),
            store,
            FakeLocalCalendar(),
            FakeClock(Instant.parse("2026-11-10T09:00:00Z"))
        )
    )

    private suspend fun composed(): Outcome<ActionStep, ActionProblem> = compose(
        ActionStep(ActionKind.CREATE_NOTE, title = "Reunión", template = TEMPLATE, due = "2027-03-04"),
        TurnTask("una nota de reunión con la plantilla"),
        VAULT,
        emptyList()
    )

    @Test
    fun `the text of its template is prepared for the card, and none is made of one that cannot be read`() = runTest {
        val unread = composed()
        store.texts[TEMPLATE] = "# {{title}}\n\n{{date}}\n\n# Agenda\n"

        assertEquals(
            listOf(
                Outcome.Failure(ActionProblem.UnknownNote("Reunion")),
                listOf(NoteDraft(RelativePath("Reunión.md"), "# Reunión\n\n2027-03-04\n\n# Agenda\n"))
            ),
            listOf(unread, composed().valueOrNull()?.content)
        )
    }

    private companion object {
        val TEMPLATE = RelativePath("Plantillas/Reunion.md")
    }
}
