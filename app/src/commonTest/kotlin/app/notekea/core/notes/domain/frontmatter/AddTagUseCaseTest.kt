package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A tag added to the tags a note writes now, never twice. */
class AddTagUseCaseTest {
    private val store = FakeNoteContentStore()

    private val addTag = AddTagUseCase(
        noteContentStore = store,
        setProperty = SetPropertyUseCase(
            noteContentStore = store,
            applyLinkUpdates = ApplyLinkUpdatesUseCase(noteContentStore = store)
        )
    )

    @Test
    fun `a tag joins the tags, and one held in any case is not added again`() = runTest {
        store.texts[NOTE] = "---\ntags: [reading]\n---\nDune\n"

        val added = addTag(vaultPath = VAULT, path = NOTE, tag = "scifi")
        val again = addTag(vaultPath = VAULT, path = NOTE, tag = "SciFi")

        assertEquals(
            expected = listOf("---\ntags: [reading, scifi]\n---\nDune\n", null),
            actual = listOf(added?.updated, again?.updated)
        )
    }

    // The audit of 2026-12-21: tags under `Tags`, as another app writes them, were replaced by the one added.
    @Test
    fun `tags under a key in capitals keep theirs and the new one, under that key`() = runTest {
        store.texts[NOTE] = "---\nTags: reading\n---\nDune\n"

        addTag(vaultPath = VAULT, path = NOTE, tag = "scifi")
        val again = addTag(vaultPath = VAULT, path = NOTE, tag = "Reading")

        assertEquals(
            expected = listOf<Any?>("---\nTags: reading, scifi\n---\nDune\n", null),
            actual = listOf(store.texts[NOTE], again)
        )
    }

    @Test
    fun `a note with no tags gets them`() = runTest {
        store.texts[NOTE] = "Dune\n"

        addTag(vaultPath = VAULT, path = NOTE, tag = "scifi")

        assertEquals(
            expected = "---\ntags:\n  - scifi\n---\nDune\n",
            actual = store.texts[NOTE]
        )
    }

    private companion object {
        const val VAULT = "/vault"
        val NOTE = RelativePath(value = "Books/Dune.md")
    }
}
