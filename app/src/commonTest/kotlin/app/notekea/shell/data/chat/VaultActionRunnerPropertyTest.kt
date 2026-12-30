package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.writing.NoteDraft
import app.notekea.shell.data.ChatRunnerFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class VaultActionRunnerPropertyTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store
    private val notes = listOf(entry(DUNE.value), entry(MAPS.value))
    private val changed = Outcome.Failure(ActionProblem.PropertyChanged("Maps", "authors"))

    private fun authors(value: String, vararg shown: Pair<RelativePath, String>) = ActionStep(
        ActionKind.SET_PROPERTY,
        listOf(DUNE, MAPS),
        property = "authors",
        value = value,
        overwritten = shown.toMap()
    )

    @Test
    fun `a list written since the card was made stays, and no note of the step is written`() = runTest {
        val before = mapOf(DUNE to "---\nauthors: Ana\n---\n", MAPS to "---\nauthors:\n  - Eva\n  - Luis\n---\n")
        store.texts += before

        assertEquals(
            listOf<Any?>(changed, changed, before),
            listOf(
                fixture.run(notes, authors("Marta", DUNE to "Ana", MAPS to "Eva")),
                fixture.run(notes, authors("Marta", DUNE to "Ana")),
                store.texts.toMap()
            )
        )
    }

    @Test
    fun `a value the card showed, or that is already the new one, is written over`() = runTest {
        store.texts += mapOf(DUNE to "---\nauthors: [Ana, Luis]\n---\n", MAPS to "---\nauthors: Marta\n---\n")

        fixture.run(notes, authors("Marta", DUNE to "Ana, Luis"))

        assertEquals(List(size = 2) { "---\nauthors: Marta\n---\n" }, listOf(store.texts[DUNE], store.texts[MAPS]))
    }

    @Test
    fun `what the plan itself writes before is not a change of the person's`() = runTest {
        fixture.holding(mapOf(DUNE to "---\nauthors: Ana\n---\n", MAPS to "# Maps\n"))
        val made = RelativePath("New.md")
        val shown = arrayOf(DUNE to "Ana")

        val done = fixture.run(
            notes,
            authors("Eva", *shown),
            ActionStep(ActionKind.WRITE_FROM_NOTES, content = listOf(NoteDraft(made, "---\nauthors: Luis\n---\n"))),
            authors("Marta", *shown).copy(notes = listOf(DUNE, MAPS, made))
        )

        assertEquals(
            listOf(true, "---\nauthors: Marta\n---\n", "---\nauthors: Marta\n---\n# Maps\n"),
            listOf(done is Outcome.Success, store.texts[DUNE], store.texts[MAPS])
        )
    }

    @Test
    fun `a note renamed by the plan is looked at, and named, as it still is`() = runTest {
        fixture.holding(mapOf(DUNE to "---\nauthors: Ana\n---\n"))
        val rename = ActionStep(ActionKind.RENAME, listOf(DUNE), title = "Arrakis")
        val renamed = rename.moves.single().second

        val done = fixture.run(notes, rename, authors("Marta").copy(notes = listOf(renamed)))

        assertEquals(
            listOf<Any?>(Outcome.Failure(ActionProblem.PropertyChanged("Dune", "authors")), setOf(DUNE)),
            listOf(done, store.texts.keys.toSet())
        )
    }

    @Test
    fun `a value written while the plan runs is not written over either`() = runTest {
        val mine = "---\nauthors: Eva\n---\n"
        store.texts[DUNE] = "---\nauthors: Ana\n---\n"

        store.onRead = {
            val isAtTheWrite = store.reads.size == READS_TO_WRITE
            if (isAtTheWrite) store.texts[DUNE] = mine
        }

        val done = fixture.run(notes, authors("Marta", DUNE to "Ana").copy(notes = listOf(DUNE)))

        assertEquals(
            listOf<Any?>(Outcome.Failure(ActionProblem.PropertyChanged("Dune", "authors")), mine),
            listOf(done, store.texts[DUNE])
        )
    }

    @Test
    fun `a tag the plan adds before is not a change of the person's`() = runTest {
        store.texts[DUNE] = "# Dune\n"

        val done = fixture.run(
            notes,
            ActionStep(ActionKind.ADD_TAG, listOf(DUNE), tag = "scifi"),
            ActionStep(ActionKind.SET_PROPERTY, listOf(DUNE), property = "tags", value = "classic")
        )

        assertEquals(
            listOf(true, false),
            listOf(done is Outcome.Success, "scifi" in store.texts.getValue(DUNE))
        )
    }

    private companion object {
        // The check before the plan, the writer's own and the one the new text is made from.
        const val READS_TO_WRITE = 3

        val DUNE = RelativePath("Books/Dune.md")
        val MAPS = RelativePath("Books/Maps.md")
    }
}
