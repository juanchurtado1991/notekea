package app.notekea.feature.templates.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.core.notes.domain.match.FuzzyMatcher
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.core.ui.mvi.effectsOf
import app.notekea.feature.templates.domain.CreateTemplatesFolderUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent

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
        runViewModelTest(::viewModel) {
            val effects = effectsOf(viewModel)
            send(TemplatePickerIntent.OnTreeChange(TREE))

            send(TemplatePickerIntent.OnOpen(TemplateTarget.NewNote(PROJECTS)))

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
    fun `a template added while it is open leaves the chosen one chosen`() = runViewModelTest(::viewModel) {
        send(TemplatePickerIntent.OnTreeChange(TREE))
        send(TemplatePickerIntent.OnOpen(TemplateTarget.CurrentNote))
        send(TemplatePickerIntent.OnSelectionMove(1))
        val chosen = names()[1]
        send(TemplatePickerIntent.OnTreeChange(TREE.withNote(entry("templates/Agenda.md"))))

        assertEquals(chosen, names()[viewModel.state.value.selectedIndex])
    }

    @Test
    fun `the vault's settings name the folder, read again at every opening`() = runViewModelTest(::viewModel) {
        send(TemplatePickerIntent.OnTreeChange(TREE))
        settings.templates = TemplateSettings.DEFAULT.copy("Snippets")
        send(TemplatePickerIntent.OnOpen(TemplateTarget.CurrentNote))

        assertEquals(
            Triple("Snippets", false, emptyList()),
            Triple(viewModel.state.value.folder, viewModel.state.value.hasFolder, names())
        )
    }

    @Test
    fun `without a templates folder, Create makes it with the example, which is listed at once`() =
        runViewModelTest(::viewModel) {
            send(TemplatePickerIntent.OnTreeChange(VaultTree.EMPTY))
            send(TemplatePickerIntent.OnOpen(TemplateTarget.CurrentNote))
            val before = viewModel.state.value.hasFolder

            send(TemplatePickerIntent.OnCreateFolderClick("Meeting notes", "# {{title}}"))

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
        runViewModelTest(::viewModel) {
            val effects = effectsOf(viewModel)

            send(TemplatePickerIntent.OnTreeChange(VaultTree.EMPTY.withFolder(TEMPLATES)))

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
        // The effects' collector runs in the background scope, which advanceUntilIdle does not wait for.
        runCurrent()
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
