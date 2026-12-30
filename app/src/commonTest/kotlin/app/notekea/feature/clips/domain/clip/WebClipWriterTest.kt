package app.notekea.feature.clips.domain.clip

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.feature.clips.domain.article.Article
import app.notekea.feature.clips.domain.section.SectionStep
import app.notekea.feature.clips.domain.update.WebSourceNote
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class WebClipWriterTest {
    private val files = FakeNoteFileOperations()
    private val store = FakeNoteContentStore()
    private var onWritten: () -> Unit = {}

    private val watched = object : NoteContentStore by store {
        override suspend fun write(vaultPath: String, path: RelativePath, content: String): Outcome<Unit, NotesError> =
            store.write(vaultPath, path, content).also { onWritten() }
    }

    private val writer = WebClipWriter(files, watched)

    @Test
    fun `a section cancelled while it is written has every page its index lists`() = runTest {
        var clipping: Job? = null
        onWritten = { clipping?.cancel() }

        clipping = launch { writer.section(VAULT, SECTION, TODAY, 1) }
        clipping.join()

        assertEquals(PAGES to PAGES, listed() to pagesThere())
    }

    @Test
    fun `a section with a page refused lists only the pages before it, and is told as failed`() = runTest {
        store.refused += RelativePath("web sources/docs/Usage.md")

        val index = writer.section(VAULT, SECTION, TODAY, 1)

        assertEquals(Triple(null, listOf("Setup"), listOf("Setup")), Triple(index, listed(), pagesThere()))
    }

    private fun listed(): List<String> = WebSourceNote.pagesOf(store.texts.getValue(INDEX)).map { it.name }

    private fun pagesThere(): List<String> = store.texts.keys
        .filter { it != INDEX }
        .map { it.nameWithoutExtension }

    private companion object {
        const val TODAY = "2026-12-30"
        val INDEX = RelativePath("web sources/Docs.md")
        val PAGES = listOf("Setup", "Usage", "Limits")

        val SECTION = SectionStep.Done(clip("Docs"), PAGES.map(::clip), emptyList())

        fun clip(title: String) = WebClip("https://x.com/$title", title, "", Article(title, listOf("What it is.")))
    }
}
