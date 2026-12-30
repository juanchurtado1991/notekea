package app.notekea.feature.templates.presentation

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.components.menus.paletteSelectionKept
import app.notekea.core.designsystem.components.menus.paletteSelectionMoved
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.core.notes.domain.match.FuzzyMatcher
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.templates.TemplateListing
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.notes.domain.templates.Templates
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.templates.domain.CreateTemplatesFolderUseCase

/** Settings are read at every opening, since Obsidian may change them. */
class TemplatePickerViewModel(
    private val vaultPath: String,
    private val vaultSettings: VaultSettingsReader,
    private val createTemplatesFolder: CreateTemplatesFolderUseCase,
    private val fuzzyMatcher: FuzzyMatcher
) : BaseViewModel<TemplatePickerState, TemplatePickerIntent, TemplatePickerEffect>(TemplatePickerState()) {
    private val templates = Templates()
    private var tree = VaultTree.EMPTY
    private var settings = TemplateSettings.DEFAULT

    override fun handleIntent(intent: TemplatePickerIntent) {
        when (intent) {
            is TemplatePickerIntent.OnOpen -> {
                open(intent.target)
            }

            TemplatePickerIntent.OnClose -> {
                close(TemplatePickerEffect.Dismissed)
            }

            TemplatePickerIntent.OnConfirm -> {
                choose(state.value.selectedIndex)
            }

            is TemplatePickerIntent.OnQueryChange -> {
                reduce { rowsFor(it.copy(query = intent.query)) }
            }

            is TemplatePickerIntent.OnRowClick -> {
                choose(intent.index)
            }

            is TemplatePickerIntent.OnSelectionMove -> {
                reduce {
                    it.copy(selectedIndex = paletteSelectionMoved(it.selectedIndex, intent.step, it.rows.size))
                }
            }

            is TemplatePickerIntent.OnCreateFolderClick -> {
                createFolder(intent)
            }

            is TemplatePickerIntent.OnTreeChange -> {
                changeTree(intent.tree)
            }
        }
    }

    private fun open(target: TemplateTarget) {
        reduce {
            rowsFor(
                TemplatePickerState(
                    true,
                    target,
                    folder = settings.folder
                )
            )
        }

        launchGuarded(::showCreateFailure) {
            settings = vaultSettings.templatesOrDefault(vaultPath)

            reduce {
                if (it.isOpen) rowsAgain(it.copy(folder = settings.folder)) else it
            }
        }
    }

    private fun changeTree(tree: VaultTree) {
        this.tree = tree

        if (state.value.isOpen) {
            reduce { rowsAgain(it) }
        }
    }

    /** The new folder is listed at once, before the vault watcher reports it. */
    private fun createFolder(intent: TemplatePickerIntent.OnCreateFolderClick) {
        if (state.value.isCreating) return

        reduce { it.copy(isCreating = true, error = null) }

        launchGuarded(::showCreateFailure) {
            val outcome = createTemplatesFolder(
                vaultPath,
                intent.exampleName,
                intent.exampleText
            )

            when (outcome) {
                is Outcome.Failure -> {
                    reduce { it.copy(isCreating = false, error = outcome.error) }
                }

                is Outcome.Success -> {
                    tree = tree.withNote(createdNote(outcome.value))
                    reduce { rowsFor(it.copy(isCreating = false)) }
                }
            }
        }
    }

    private fun showCreateFailure(throwable: Throwable) {
        logger.w(throwable) { UNEXPECTED_MESSAGE }

        reduce {
            it.copy(isCreating = false, error = NotesError.OperationFailed(settings.folder))
        }
    }

    private fun choose(index: Int) {
        val row = state.value.rows.getOrNull(index) ?: return

        close(TemplatePickerEffect.TemplateChosen(row.path, state.value.target))
    }

    private fun close(effect: TemplatePickerEffect) {
        reduce { TemplatePickerState(folder = settings.folder) }
        emit(effect)
    }

    private fun rowsAgain(state: TemplatePickerState): TemplatePickerState =
        rowsFor(state, state.rows.getOrNull(state.selectedIndex))

    private fun rowsFor(state: TemplatePickerState, selected: TemplatePickerRow? = null): TemplatePickerState {
        val listing = templates.listing(tree, settings)

        val found = (listing as? TemplateListing.Found)?.templates.orEmpty().map {
            TemplatePickerRow(it, templates.nameOf(it, settings))
        }

        val rows = found
            .mapNotNull { row ->
                fuzzyMatcher.match(state.query, row.name)?.let {
                    row to it
                }
            }.sortedByDescending { (_, match) -> match.score }
            .map { (row, _) -> row }

        return state.copy(
            rows = rows,
            selectedIndex = paletteSelectionKept(rows, { row, kept -> row.path == kept.path }, selected),
            hasFolder = listing != TemplateListing.NoFolder,
            hasTemplates = found.isNotEmpty()
        )
    }

    private fun createdNote(path: RelativePath): NoteEntry = NoteEntry(NoteFile(path, null, null), NoteMetadata.NONE)

    companion object {
        private const val UNEXPECTED_MESSAGE = "The template picker failed unexpectedly"
    }
}
