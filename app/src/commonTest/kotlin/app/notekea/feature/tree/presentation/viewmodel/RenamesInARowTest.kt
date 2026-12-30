package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.notes.domain.files.NoteFixtures.path
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class RenamesInARowTest : VaultTreeViewModelTestBase() {
    private fun TestScope.after(text: String, vararg renames: Pair<String, String>): String? {
        listOf("F/x.md", "D.md", INDEX).forEach {
            scanner.addNote(file(it))
            contents.texts[path(it)] = ""
        }

        contents.texts[path(INDEX)] = text
        val viewModel = startedViewModel()
        val slowDisk = CompletableDeferred<Unit>()
        contents.readGate = slowDisk

        renames.map { (from, to) -> path(from) to path(to) }.forEach { (from, to) ->
            contents.texts.keys.filter { it.isWithin(from) }.forEach {
                contents.texts[it.rebased(from, to)] = contents.texts.remove(it).orEmpty()
            }

            viewModel.onIntent(VaultTreeIntent.OnEntryRenamed(from, to))
        }

        slowDisk.complete(Unit)
        advanceUntilIdle()

        return contents.texts.values
            .singleOrNull { MARK in it }
            ?.removeSuffix(MARK)
    }

    @Test
    fun `a folder is renamed, then a note in it`() = runTest(testDispatcher) {
        assertEquals("[[G/y]] and [t](G/y.md)", after("[[F/x]] and [t](F/x.md)$MARK", "F" to "G", "G/x.md" to "G/y.md"))
    }

    @Test
    fun `a note is renamed, then its folder`() = runTest(testDispatcher) {
        assertEquals("[[G/y]] and [t](G/y.md)", after("[[F/x]] and [t](F/x.md)$MARK", "F/x.md" to "F/y.md", "F" to "G"))
    }

    @Test
    fun `a note is renamed twice`() = runTest(testDispatcher) {
        assertEquals(
            "[[F/z]] and [t](F/z.md)",
            after("[[F/x]] and [t](F/x.md)$MARK", "F/x.md" to "F/y.md", "F/y.md" to "F/z.md")
        )
    }

    @Test
    fun `a note is renamed and named back`() = runTest(testDispatcher) {
        assertEquals(
            "[[F/x]] and [t](F/x.md)",
            after("[[F/x]] and [t](F/x.md)$MARK", "F/x.md" to "F/y.md", "F/y.md" to "F/x.md")
        )
    }

    @Test
    fun `a note takes the name another had for a moment`() = runTest(testDispatcher) {
        assertEquals(
            "[[F/z]] and [[y]]",
            after("[[F/x]] and [[D]]$MARK", "F/x.md" to "F/y.md", "F/y.md" to "F/z.md", "D.md" to "F/y.md")
        )
    }

    @Test
    fun `the note with the links is renamed too`() = runTest(testDispatcher) {
        assertEquals(
            "[[G/x]] and [t](G/x.md)",
            after("[[F/x]] and [t](F/x.md)$MARK", "F" to "G", INDEX to "Contents.md")
        )
    }

    @Test
    fun `a note already updated is left as it is when another is renamed meanwhile`() = runTest(testDispatcher) {
        listOf("A/One.md", "A/Two.md", "A/index.md", "index.md").forEach {
            scanner.addNote(file(it))
            contents.texts[path(it)] = ""
        }

        contents.texts[path("A/One.md")] = "[i](index.md)"
        val viewModel = startedViewModel()

        fun moved(from: String, to: String) {
            contents.texts[path(to)] = contents.texts.remove(path(from)).orEmpty()
            viewModel.onIntent(VaultTreeIntent.OnEntryRenamed(path(from), path(to)))
        }

        contents.onRead = {
            contents.onRead = {}
            moved("A/Two.md", "A/B/Two.md")
        }

        moved("A/One.md", "A/B/One.md")
        advanceUntilIdle()

        assertEquals("[i](../index.md)", contents.texts[path("A/B/One.md")])
    }

    @Test
    fun `an entry renamed before the vault is scanned has its links updated once it is`() = runTest(testDispatcher) {
        rememberedOnly(INDEX)
        contents.texts[path(INDEX)] = "![[pics/cat.png]]"
        val scan = CompletableDeferred<Unit>()
        scanner.scanGate = scan
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnEntryRenamed(path("pics"), path("photos")))
        advanceUntilIdle()
        scanner.addAttachment(file("photos/cat.png"))
        scan.complete(Unit)
        advanceUntilIdle()

        assertEquals("![[photos/cat.png]]", contents.texts[path(INDEX)])
    }

    @Test
    fun `a vault that cannot be scanned keeps no rename waiting, nor the window closing`() = runTest(testDispatcher) {
        rememberedOnly(INDEX, "D.md")
        contents.texts[path(INDEX)] = "[[D]]"
        scanner.failure = NotesError.PermissionDenied(VAULT)
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnEntryRenamed(path("D.md"), path("E.md")))
        val flushed = CompletableDeferred<Unit>()
        viewModel.onIntent(VaultTreeIntent.OnFlushRequest(flushed))
        advanceUntilIdle()

        assertEquals("[[E]]" to true, contents.texts[path(INDEX)] to flushed.isCompleted)
    }

    private fun rememberedOnly(vararg notes: String) = notes.forEach {
        metadataCache.entries[path(it)] = entry(it)
        scanner.addNote(file(it))
        contents.texts[path(it)] = ""
    }

    private companion object {
        const val INDEX = "Index.md"
        const val MARK = "\n\nThe index."
    }
}
