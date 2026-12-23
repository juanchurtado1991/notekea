package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each note made from a template is filled from its own, whatever is made, moved or named before it is. */
@OptIn(ExperimentalCoroutinesApi::class)
class NotesFromTemplatesTest : VaultTreeViewModelTestBase() {
    private val first = path("$PROJECTS/Untitled.md")
    private val second = path("$PROJECTS/Untitled 1.md")

    // A tree with a first note made from the template, its name still to type.
    private fun TestScope.withFirst(): VaultTreeViewModel {
        contents.texts[path(MEETING_TEMPLATE)] = "# {{title}}\n"
        listOf(first, second).forEach { contents.texts[it] = "" }

        operations.onMove = { from, to ->
            contents.texts.keys.filter { it.isWithin(from) }.forEach {
                contents.texts[it.rebased(from, to)] = contents.texts.remove(it).orEmpty()
            }
        }

        val viewModel = startedViewModel()
        viewModel.onIntent(fromTemplate())
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `a second note made before the first is named leaves both filled`() = runTest(testDispatcher) {
        val viewModel = withFirst()

        viewModel.onIntent(fromTemplate())
        advanceUntilIdle()
        viewModel.onIntent(VaultTreeIntent.OnRenameTextChange("Kickoff"))
        viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
        advanceUntilIdle()

        assertEquals(
            listOf("# Untitled\n", "# Kickoff\n"),
            listOf(contents.texts[first], contents.texts[path("$PROJECTS/Kickoff.md")])
        )
    }

    @Test
    fun `a second note made while the first's name goes to the disk keeps its own name to type`() =
        runTest(testDispatcher) {
            val viewModel = withFirst()
            viewModel.onIntent(VaultTreeIntent.OnRenameTextChange("Kickoff"))
            val slowMove = CompletableDeferred<Unit>()
            operations.beforeMove = { slowMove.await() }
            viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
            viewModel.onIntent(fromTemplate())
            advanceUntilIdle()
            slowMove.complete(Unit)
            advanceUntilIdle()
            val named = viewModel.state.value.renaming
                ?.path
            named?.let { contents.texts[it] = "" }
            viewModel.onIntent(VaultTreeIntent.OnRenameCancel)
            advanceUntilIdle()

            assertEquals(
                listOf("# Kickoff\n", "# ${named?.nameWithoutExtension}\n"),
                listOf(contents.texts[path("$PROJECTS/Kickoff.md")], named?.let { contents.texts[it] })
            )
        }

    @Test
    fun `a note moved before it is named is filled where it went`() = runTest(testDispatcher) {
        val viewModel = withFirst()
        contents.texts.remove(first)
        contents.texts[path("Work/Untitled.md")] = ""

        viewModel.onIntent(VaultTreeIntent.OnMovedByChat(path(PROJECTS), path("Work")))
        advanceUntilIdle()

        assertEquals("# Untitled\n", contents.texts[path("Work/Untitled.md")])
    }
}
