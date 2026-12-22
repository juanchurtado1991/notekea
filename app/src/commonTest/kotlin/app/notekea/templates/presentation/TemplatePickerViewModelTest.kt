package app.notekea.templates.presentation

import androidx.lifecycle.viewModelScope
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.FuzzyMatcher
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.effectsOf
import app.notekea.templates.domain.CreateTemplatesFolderUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The template picker over real use cases and fakes. */
@OptIn(ExperimentalCoroutinesApi::class)
class TemplatePickerViewModelTest : ViewModelTestBase() {
    private val settings = FakeVaultSettingsReader()
    private val operations = FakeNoteFileOperations()
    private val store = FakeNoteContentStore()
    private val viewModel by lazy {
        TemplatePickerViewModel(
            VAULT,
            settings,
            CreateTemplatesFolderUseCase(
                settings,
                operations,
                store
            ),
            FuzzyMatcher()
        )
    }

    @Test
    fun `it lists the folder's templates, typing finds them by name, and Enter chooses one for its target`() =
        runPickerTest {
            val effects = effectsOf(viewModel)
            send(TemplatePickerIntent.OnTreeChange(TREE))

            send(
                TemplatePickerIntent.OnOpen(
                    TemplateTarget.NewNote(PROJECTS)
                )
            )

            val all = names()
            send(TemplatePickerIntent.OnQueryChange("wkr"))
            val found = names()
            send(TemplatePickerIntent.OnConfirm)

            assertEquals(
                listOf(
                    listOf("Meeting notes", "Work/Weekly review"),
                    listOf("Work/Weekly review"),
                    listOf(
                        TemplatePickerEffect.TemplateChosen(
                            RelativePath("templates/Work/Weekly review.md"),
                            TemplateTarget.NewNote(PROJECTS)
                        )
                    ),
                    false
                ),
                listOf(all, found, effects.toList(), viewModel.state.value.isOpen)
            )
        }

    @Test
    fun `the vault's settings name the folder, read again at every opening`() = runPickerTest {
        send(TemplatePickerIntent.OnTreeChange(TREE))
        settings.templates = TemplateSettings.DEFAULT.copy("Snippets")
        send(TemplatePickerIntent.OnOpen(TemplateTarget.CurrentNote))

        assertEquals(
            Triple("Snippets", false, emptyList()),
            Triple(viewModel.state.value.folder, viewModel.state.value.hasFolder, names())
        )
    }

    @Test
    fun `without a templates folder, Create makes it with the example, which is listed at once`() = runPickerTest {
        send(TemplatePickerIntent.OnTreeChange(VaultTree.EMPTY))
        send(TemplatePickerIntent.OnOpen(TemplateTarget.CurrentNote))
        val before = viewModel.state.value.hasFolder

        send(
            TemplatePickerIntent.OnCreateFolderClick(
                "Meeting notes",
                "# {{title}}"
            )
        )

        assertEquals(
            listOf(false, true, listOf("Meeting notes"), "# {{title}}"),
            listOf(
                before,
                viewModel.state.value.hasFolder,
                names(),
                store.texts[RelativePath("templates/Meeting notes.md")]
            )
        )
    }

    @Test
    fun `closing without choosing says so, and an empty folder or a search matching nothing is told apart`() =
        runPickerTest {
            val effects = effectsOf(viewModel)

            send(
                TemplatePickerIntent.OnTreeChange(
                    VaultTree.EMPTY.withFolder(TEMPLATES)
                )
            )

            send(TemplatePickerIntent.OnOpen(TemplateTarget.CurrentNote))
            val empty = viewModel.state.value.hasFolder to viewModel.state.value.hasTemplates
            send(TemplatePickerIntent.OnTreeChange(TREE))
            send(TemplatePickerIntent.OnQueryChange("zzz"))
            val noMatch = viewModel.state.value.hasTemplates to names()
            send(TemplatePickerIntent.OnClose)

            assertEquals(
                listOf(
                    true to false,
                    true to emptyList<String>(),
                    listOf(TemplatePickerEffect.Dismissed)
                ),
                listOf(empty, noMatch, effects.toList())
            )
        }

    private fun names(): List<String> = viewModel.state.value.rows
        .map { it.name }

    private fun TestScope.send(intent: TemplatePickerIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
        // The effects' collector runs in the background scope, which waiting until idle does not wait for.
        runCurrent()
    }

    private fun runPickerTest(body: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) {
        try {
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    companion object {
        private val PROJECTS = RelativePath("Projects")
        private val TEMPLATES = RelativePath("templates")
        private val TREE = listOf(
            "templates/Meeting notes.md",
            "templates/Work/Weekly review.md",
            "Projects/Plan.md"
        ).fold(VaultTree.EMPTY) { tree, path ->
            tree.withNote(entry(path))
        }
    }
}
