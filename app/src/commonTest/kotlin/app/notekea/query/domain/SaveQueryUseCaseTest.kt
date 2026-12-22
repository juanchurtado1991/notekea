package app.notekea.query.domain

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A query saved to a note, as a block at its end. */
class SaveQueryUseCaseTest {
    private val store = FakeNoteContentStore()
    private val apply = ApplyLinkUpdatesUseCase(store)
    private val saveQuery = SaveQueryUseCase(store, apply, QueryYaml())

    @Test
    fun `a query is saved at the end of the note as a block`() = runTest {
        store.texts[NOTE] = "---\ntags: [a]\n---\nDune\n\n"
        val query = VaultQuery(columns = listOf("rating"))

        saveQuery(VAULT, NOTE, query)

        assertEquals(
            "---\ntags: [a]\n---\nDune\n\n```query\ncolumns: [rating]\n```\n",
            store.texts[NOTE]
        )
    }

    @Test
    fun `a query the note already holds is not saved twice, and another one is`() = runTest {
        store.texts[NOTE] = "Dune\n"
        val rated = VaultQuery(columns = listOf("rating"))

        repeat(5) { saveQuery(VAULT, NOTE, rated) }

        saveQuery(VAULT, NOTE, VaultQuery(columns = listOf("author")))

        assertEquals(
            "Dune\n\n```query\ncolumns: [rating]\n```\n\n```query\ncolumns: [author]\n```\n",
            store.texts[NOTE]
        )
    }

    @Test
    fun `an empty query in an empty note is a block with nothing in it`() = runTest {
        store.texts[NOTE] = ""

        saveQuery(VAULT, NOTE, VaultQuery())

        assertEquals(
            "```query\n```\n",
            store.texts[NOTE]
        )
    }

    private companion object {
        const val VAULT = "/vault"
        val NOTE = RelativePath("Books/Dune.md")
    }
}
