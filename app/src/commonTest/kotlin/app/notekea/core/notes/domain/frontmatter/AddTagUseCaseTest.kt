package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.RewriteProblem
import app.notekea.core.notes.domain.text.NoteDocument
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class AddTagUseCaseTest {
    private val store = FakeNoteContentStore()

    private val addTag = AddTagUseCase(store, SetPropertyUseCase(store, ApplyLinkUpdatesUseCase(store)))

    @Test
    fun `a tag joins the tags, and one held in any case is not added again`() = runTest {
        store.texts[NOTE] = "---\ntags: [reading]\n---\nDune\n"

        val added = addTag(VAULT, NOTE, "scifi")
        val again = addTag(VAULT, NOTE, "SciFi")

        assertEquals(
            listOf("---\ntags: [reading, scifi]\n---\nDune\n", Outcome.Success(null)),
            listOf(added.valueOrNull()?.updated, again)
        )
    }

    @Test
    fun `tags under a key in capitals keep theirs and the new one, under that key`() = runTest {
        store.texts[NOTE] = "---\nTags: reading\n---\nDune\n"

        addTag(VAULT, NOTE, "scifi")
        val again = addTag(VAULT, NOTE, "Reading")

        assertEquals(
            listOf<Any?>("---\nTags: reading, scifi\n---\nDune\n", Outcome.Success(null)),
            listOf(store.texts[NOTE], again)
        )
    }

    @Test
    fun `a note with no tags gets them`() = runTest {
        store.texts[NOTE] = "Dune\n"

        addTag(VAULT, NOTE, "scifi")

        assertEquals("---\ntags:\n  - scifi\n---\nDune\n", store.texts[NOTE])
    }

    @Test
    fun `tags in a list over several lines keep theirs, their quotes and the new one`() = runTest {
        store.texts[NOTE] = "---\ntags: [\n  reading, # mine\n  \"to read\"\n]\nrating: 4\n---\nDune\n"

        addTag(VAULT, NOTE, "scifi")

        assertEquals("---\ntags: [reading, \"to read\", scifi]\nrating: 4\n---\nDune\n", store.texts[NOTE])
    }

    @Test
    fun `tags only the source can edit are left as they are, and it is said`() = runTest {
        val notes = listOf("tags:\n  - reading\n  - a long\n    one", "tags: |\n  reading")
            .map { "---\n$it\n---\nDune\n" }

        val left = notes.map { note ->
            store.texts[NOTE] = note
            addTag(VAULT, NOTE, "scifi") to store.texts[NOTE]
        }

        assertEquals(notes.map { Outcome.Failure(RewriteProblem.Unreadable) to it }, left)
    }

    @Test
    fun `tags under the key tag are the note's too, and the new one joins them there`() = runTest {
        store.texts[NOTE] = "---\ntag: work\n---\nDune\n"

        addTag(VAULT, NOTE, "scifi")
        val again = addTag(VAULT, NOTE, "work")
        val header = NoteDocument.fromText(store.texts.getValue(NOTE)).header

        assertEquals(
            listOf<Any?>("---\ntag: work, scifi\n---\nDune\n", Outcome.Success(null), listOf("work", "scifi")),
            listOf(store.texts[NOTE], again, FrontmatterReader().metadataOf(header).tags)
        )
    }

    private companion object {
        const val VAULT = "/vault"
        val NOTE = RelativePath("Books/Dune.md")
    }
}
