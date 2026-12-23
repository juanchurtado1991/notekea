package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.KeepUnsavedTextUseCase
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.ViewModelHost
import kotlinx.coroutines.Job

/**
 * The charts of the vault at [vaultPath]: the list of its `.canvas` files, a new chart under the name given, and
 * each chart open in a tab, every change saved to its file a moment after the last ([SAVE_DELAY_MILLIS]). It routes
 * the intents; its files are [ChartFiles]'s and its editing [ChartEditing]'s.
 */
class ChartsViewModel(
    private val vaultPath: String,
    private val store: NoteContentStore,
    files: NoteFileOperations,
    keepUnsaved: KeepUnsavedTextUseCase,
    codec: ChartCodec,
    validateFileName: ValidateFileNameUseCase,
    findLinkers: FindLinkersUseCase
) : BaseViewModel<ChartsState, ChartsIntent, ChartsEffect>(ChartsState()) {
    private val host = object :
        ChartsHost,
        ViewModelHost<ChartsState, ChartsEffect> by hostOf(::logUnexpected) {
        override fun launchLogged(message: String, block: suspend () -> Unit): Job =
            this@ChartsViewModel.launchLogged(message, block = block)

        override suspend fun read(path: RelativePath): Chart? {
            val text = store.read(vaultPath, path) ?: return null
            return codec.read(text)
        }
    }

    private val chartFiles = ChartFiles(
        host,
        vaultPath,
        store,
        files,
        codec,
        validateFileName,
        findLinkers
    )

    private val editing = ChartEditing(
        host,
        vaultPath,
        store,
        keepUnsaved,
        codec
    )

    override fun handleIntent(intent: ChartsIntent) {
        when (intent) {
            is ChartsIntent.OnFilesChange -> {
                chartFiles.filesChanged(intent.attachments)
                editing.reread()
            }

            is ChartsIntent.OnNotesChange -> {
                chartFiles.notesChanged(intent.notes)
            }

            is ChartsIntent.OnShownChange -> {
                chartFiles.listShown(intent.isListShown)
                editing.opened(intent.open)
            }

            is ChartsIntent.OnFindChange -> {
                reduce { it.copy(find = intent.text) }
            }

            ChartsIntent.OnCreate -> {
                reduce { it.copy(isNaming = true, nameError = null) }
            }

            is ChartsIntent.OnCreateNamed -> {
                chartFiles.create(intent.name)
            }

            ChartsIntent.OnNameDismiss -> {
                reduce { it.copy(isNaming = false, nameError = null) }
            }

            is ChartsIntent.OnRenameRequest -> {
                reduce { it.copy(renaming = intent.path, nameError = null) }
            }

            is ChartsIntent.OnRenameNamed -> {
                chartFiles.rename(intent.name, editing::save)
            }

            ChartsIntent.OnRenameDismiss -> {
                reduce { it.copy(renaming = null, nameError = null) }
            }

            is ChartsIntent.OnDuplicate -> {
                chartFiles.duplicate(intent)
            }

            is ChartsIntent.OnReveal -> {
                emit(ChartsEffect.Reveal(intent.path))
            }

            is ChartsIntent.OnDeleteRequest -> {
                chartFiles.askDelete(intent.path)
            }

            ChartsIntent.OnDeleteConfirm -> {
                chartFiles.delete()
            }

            ChartsIntent.OnDeleteDismiss -> {
                reduce { it.copy(deleting = null) }
            }

            is ChartsIntent.OnMoved -> {
                editing.moved(intent.from, intent.to)
            }

            is ChartsIntent.OnEmbedShown -> {
                editing.embedded(intent.path, intent.isShown)
            }

            is ChartsIntent.OnFlushRequest -> {
                launchGuarded(::logUnexpected) {
                    intent.done.complete(editing.saveAll())
                }
            }

            is ChartsIntent.OnOpen -> {
                emit(ChartsEffect.OpenChart(intent.path))
            }

            is ChartsIntent.OnEdit -> {
                editing.edit(intent)
            }

            is ChartsIntent.OnUndo -> {
                editing.undo(intent.path)
            }

            is ChartsIntent.OnRedo -> {
                editing.redo(intent.path)
            }

            is ChartsIntent.OnDragEnd -> {
                editing.dragEnded(intent.path)
            }
        }
    }

    private fun logUnexpected(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR }
    }

    companion object {
        const val SAVE_DELAY_MILLIS = 600L
        private const val UNEXPECTED_ERROR = "Unexpected error in the charts"
    }
}
