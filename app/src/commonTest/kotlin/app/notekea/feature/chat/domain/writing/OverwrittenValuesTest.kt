package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class OverwrittenValuesTest {
    private val composer = ComposeNotesUseCase(
        FakeLlmEngine(),
        NoteTextCache(FakeNoteContentStore()),
        GhostTextNotesReader(),
        GhostModelJson()
    )

    private val notes = listOf(
        noteOf(DUNE, "authors", PropertyValue.Items(listOf("Ana", "Luis"))),
        noteOf(SAPIENS, "Authors", PropertyValue.Text("Marta")),
        noteOf(MAPS, "authors", PropertyValue.Other("authors:\n  first: Eva\n  last: Ruiz")),
        entry(PLAIN.value)
    )

    private val step = ActionStep(
        ActionKind.SET_PROPERTY,
        listOf(DUNE, SAPIENS, MAPS, PLAIN),
        property = "authors",
        value = "Marta"
    )

    private fun noteOf(path: RelativePath, key: String, value: PropertyValue) =
        entry(path.value, metadata = NoteMetadata.NONE.copy(properties = listOf(NoteProperty(key, value))))

    private suspend fun overwritten(step: ActionStep, vararg earlier: ActionStep): Map<RelativePath, String>? =
        composer(step, TurnTask("the author is Marta"), VAULT, notes, earlier.toList()).valueOrNull()?.overwritten

    @Test
    fun `the step holds what each note has, a list and an unread one too, and shows what it changes`() = runTest {
        val held = overwritten(step).orEmpty()

        assertEquals(
            listOf(
                mapOf(DUNE to "Ana, Luis", SAPIENS to "Marta", MAPS to "first: Eva\nlast: Ruiz"),
                mapOf(DUNE to "Ana, Luis", MAPS to "first: Eva\nlast: Ruiz")
            ),
            listOf(held, OverwrittenValues.shown(step.copy(overwritten = held), emptyList()))
        )
    }

    @Test
    fun `what the card writes before counts, in a note it renamed too`() = runTest {
        val renamed = RelativePath("Books/Arrakis.md")
        val before = ActionStep(ActionKind.SET_PROPERTY, listOf(DUNE), property = "authors", value = "Eva")
        val rename = ActionStep(ActionKind.RENAME, listOf(DUNE), title = "Arrakis")
        val on = step.copy(notes = listOf(renamed))
        val held = on.copy(overwritten = overwritten(on, before, rename).orEmpty())

        assertEquals(
            listOf(mapOf(renamed to "Ana, Luis"), mapOf(renamed to "Eva")),
            listOf(listOf(rename), listOf(before, rename)).map { OverwrittenValues.shown(held, it) }
        )
    }

    @Test
    fun `a step before it left out takes its value back to the note's path`() {
        val rename = ActionStep(ActionKind.RENAME, listOf(DUNE), title = "Arrakis")
        val renamed = rename.moves.single().second
        val on = step.copy(notes = listOf(renamed), overwritten = mapOf(renamed to "Eva"))
        assertEquals(mapOf(DUNE to "Eva"), PlanPaths.of(listOf(rename, on), setOf(0)).last().overwritten)
    }

    private companion object {
        val DUNE = RelativePath("Books/Dune.md")
        val SAPIENS = RelativePath("Books/Sapiens.md")
        val MAPS = RelativePath("Books/Maps.md")
        val PLAIN = RelativePath("Books/Plain.md")
    }
}
