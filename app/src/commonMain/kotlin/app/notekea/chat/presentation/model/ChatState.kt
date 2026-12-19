package app.notekea.chat.presentation.model

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.actions.NewNotePlace
import app.notekea.chat.domain.context.AttachedFile
import app.notekea.chat.domain.context.WorkContext
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ModelTier
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The chat panel: its [entries] (oldest first), the [question] being written, the [scope] it will be asked of (the
 * open note is [noteName], its folder [folderName]) and the model in use ([tier]); where the person is ([working]) as
 * chips, the place told only once added ([isPlaceShared], 2026-12-14), the selection unless removed.
 */
data class ChatState(
    val entries: List<ChatEntry> = emptyList(),
    val question: String = "",
    val scope: ChatScope = ChatScope.VAULT,
    val model: ModelReadiness = ModelReadiness.CHECKING,
    val tier: ModelTier? = null,
    val contextUsage: Float = 0f,
    val isCompacting: Boolean = false,
    val isIndexReady: Boolean = false,
    val noteName: String? = null,
    val folderName: String? = null,
    val working: WorkContext? = null,
    val isPlaceShared: Boolean = false,
    val isSelectedHidden: Boolean = false,
    // The folders a note the chat creates can go to, the vault's root first.
    val folders: List<RelativePath> = emptyList(),
    // A file dropped on the chat, read, which the next request carries; [isDropping] while one is dragged over it,
    // [isReading] while one dropped is read, and what to say of the last drop ([attachProblem]).
    val attached: AttachedFile? = null,
    val isDropping: Boolean = false,
    val isReading: Boolean = false,
    val attachProblem: AttachProblem? = null
) {
    /** The state for a vault that holds [notes] and [folders]: the folders a new note can go to. */
    fun holding(notes: Collection<NoteEntry>, folders: Collection<RelativePath>): ChatState =
        copy(folders = NewNotePlace.foldersOf(notes = notes, known = folders))

    val isAnswering: Boolean get() = entries.lastOrNull()?.isAnswering == true

    /** What the model is told of where the person is: the place added, or the selection, with where it was made. */
    val shared: WorkContext?
        get() {
            val context = working ?: return null
            val isSelectionShared = context.selected != null && !isSelectedHidden
            if (!isPlaceShared && !isSelectionShared) return null
            return if (isSelectedHidden) context.copy(selected = null) else context
        }

    val canSend: Boolean
        get() =
            question.isNotBlank() &&
                !isAnswering &&
                model == ModelReadiness.READY &&
                isIndexReady &&
                !isReading
}
