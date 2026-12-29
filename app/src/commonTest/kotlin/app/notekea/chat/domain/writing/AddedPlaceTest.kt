package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The card says under which headings a text goes before Do it (the review of 2026-12-28: nothing told a task put after
 * the last one, or a text put in the first of two sections of one name).
 */
class AddedPlaceTest {
    private val store = FakeNoteContentStore().apply { texts[WEEK] = TEXT }

    private val compose = ComposeNotesUseCase(
        FakeLlmEngine(),
        NoteTextCache(store),
        GhostTextNotesReader()
    )

    private suspend fun placesOf(
        kind: ActionKind,
        text: String,
        note: RelativePath = WEEK,
        earlier: List<ActionStep> = emptyList()
    ): List<String>? {
        val step = ActionStep(kind, listOf(note), text = text)
        val composed = compose(step, TurnTask("zet het erbij"), VAULT, listOf(entry(note.value)), earlier)
        return composed.valueOrNull()?.places?.get(note)
    }

    @Test
    fun `a task goes after the note's last open one, a text at its end or under the heading it writes`() = runTest {
        assertEquals(
            listOf(
                listOf("Week › Taken"),
                listOf("Week › Vrijdag"),
                listOf("Week › Taken"),
                listOf("Week")
            ),
            listOf(
                placesOf(ActionKind.ADD_TASK, "Ana bellen"),
                placesOf(ActionKind.APPEND_TEXT, "Regen verwacht."),
                placesOf(ActionKind.APPEND_TEXT, "## Taken\nEerst de tent."),
                placesOf(ActionKind.APPEND_TEXT, "## Zaterdag\nUitslapen.")
            )
        )
    }

    @Test
    fun `one of two headings written alike says which it is, and parts that go apart say each`() = runTest {
        store.texts[WEEK] = "# Week\n\n## Plan\n\nTent\n\n## Plan\n\nBoot\n\n## Eten\n\nBrood\n"

        assertEquals(
            listOf(listOf("Week › Plan (1/2)"), listOf("Week › Plan (1/2)", "Week › Eten")),
            listOf(
                placesOf(ActionKind.APPEND_TEXT, "## Plan\nTouw"),
                placesOf(ActionKind.APPEND_TEXT, "## Plan\nTouw\n\n## Eten\nKaas")
            )
        )
    }

    @Test
    fun `what the changes before it add to the note counts, and a note of no headings has no place`() = runTest {
        val section = ActionStep(ActionKind.APPEND_TEXT, listOf(WEEK), text = "## Zaterdag\nUitslapen.")
        store.texts[FOOD] = "Brood\n"

        assertEquals(
            listOf(listOf("Week › Zaterdag"), listOf("")),
            listOf(
                placesOf(ActionKind.APPEND_TEXT, "Regen verwacht.", earlier = listOf(section)),
                placesOf(ActionKind.APPEND_TEXT, "Kaas", FOOD)
            )
        )
    }

    private companion object {
        val WEEK = RelativePath("Reis/Week.md")
        val FOOD = RelativePath("Reis/Eten.md")
        const val TEXT = "# Week\n\n## Taken\n\n- [ ] Tent kopen\n- [x] Boot huren\n\n## Vrijdag\n\nOm acht uur weg.\n"
    }
}
