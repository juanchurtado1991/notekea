package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.ViewModelHost
import kotlinx.coroutines.CoroutineScope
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
    codec: ChartCodec,
    validateFileName: ValidateFileNameUseCase,
    findLinkers: FindLinkersUseCase,
    closing: CoroutineScope
) : BaseViewModel<ChartsState, ChartsIntent, ChartsEffect>(initialState = ChartsState()) {
    private val host = object :
        ChartsHost,
        ViewModelHost<ChartsState, ChartsEffect> by hostOf(onError = ::logUnexpected) {
        override fun launchLogged(message: String, block: suspend () -> Unit): Job =
            this@ChartsViewModel.launchLogged(message = message, block = block)

        override suspend fun read(path: RelativePath): Chart? {
            val text = store.read(vaultPath = vaultPath, path = path) ?: return null
            return codec.read(json = text)
        }
    }

    private val chartFiles = ChartFiles(
        host = host,
        vaultPath = vaultPath,
        store = store,
        files = files,
        codec = codec,
        validateFileName = validateFileName,
        findLinkers = findLinkers
    )

    private val editing = ChartEditing(
        host = host,
        vaultPath = vaultPath,
        store = store,
        files = files,
        codec = codec,
        closing = closing
    )

    override fun handleIntent(intent: ChartsIntent) {
        when (intent) {
            is ChartsIntent.OnFilesChange -> {
                chartFiles.filesChanged(attachments = intent.attachments)
                editing.embed(paths = state.value.embedded.keys.toList())
                editing.reread()
            }

            is ChartsIntent.OnNotesChange -> {
                chartFiles.notesChanged(notes = intent.notes)
            }

            is ChartsIntent.OnShownChange -> {
                chartFiles.listShown(isShown = intent.isListShown)
                editing.shown(open = intent.open)
            }

            is ChartsIntent.OnFindChange -> {
                reduce { it.copy(find = intent.text) }
            }

            ChartsIntent.OnCreate -> {
                reduce { it.copy(isNaming = true, nameError = null) }
            }

            is ChartsIntent.OnCreateNamed -> {
                chartFiles.create(name = intent.name)
            }

            ChartsIntent.OnNameDismiss -> {
                reduce { it.copy(isNaming = false, nameError = null) }
            }

            is ChartsIntent.OnRenameRequest -> {
                reduce { it.copy(renaming = intent.path, nameError = null) }
            }

            is ChartsIntent.OnRenameNamed -> {
                chartFiles.rename(name = intent.name, saveFirst = editing::saveNow)
            }

            ChartsIntent.OnRenameDismiss -> {
                reduce { it.copy(renaming = null, nameError = null) }
            }

            is ChartsIntent.OnDuplicate -> {
                chartFiles.duplicate(intent = intent)
            }

            is ChartsIntent.OnReveal -> {
                emit(effect = ChartsEffect.Reveal(path = intent.path))
            }

            is ChartsIntent.OnDeleteRequest -> {
                chartFiles.askDelete(path = intent.path)
            }

            ChartsIntent.OnDeleteConfirm -> {
                chartFiles.delete()
            }

            ChartsIntent.OnDeleteDismiss -> {
                reduce { it.copy(deleting = null) }
            }

            is ChartsIntent.OnEmbed -> {
                if (intent.path !in state.value.embedded) editing.embed(paths = listOf(intent.path))
            }

            is ChartsIntent.OnOpen -> {
                emit(effect = ChartsEffect.OpenChart(path = intent.path))
            }

            is ChartsIntent.OnEdit -> {
                editing.edit(intent = intent)
            }

            is ChartsIntent.OnUndo -> {
                editing.undo(path = intent.path)
            }

            is ChartsIntent.OnRedo -> {
                editing.redo(path = intent.path)
            }

            is ChartsIntent.OnDragEnd -> {
                editing.dragEnded(path = intent.path)
            }
        }
    }

    override fun onCleared() {
        editing.saveOnClose()
        super.onCleared()
    }

    private fun logUnexpected(throwable: Throwable) {
        logger.e(throwable = throwable) { UNEXPECTED_ERROR }
    }

    companion object {
        const val SAVE_DELAY_MILLIS = 600L
        private const val UNEXPECTED_ERROR = "Unexpected error in the charts"
    }
}
