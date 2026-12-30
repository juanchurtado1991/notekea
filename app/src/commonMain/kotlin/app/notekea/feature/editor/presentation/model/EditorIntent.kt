package app.notekea.feature.editor.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.text.TextEdit
import app.notekea.core.ui.mvi.FeedIntent
import app.notekea.feature.editor.domain.blocks.PieceContent
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.domain.editing.TableAction
import app.notekea.feature.editor.domain.embeds.Embed
import app.notekea.feature.editor.presentation.reading.ReadLink
import kotlinx.coroutines.CompletableDeferred

sealed interface EditorIntent {
    sealed interface Edit : EditorIntent

    sealed interface Find : EditorIntent

    sealed interface Note : EditorIntent

    sealed interface Navigation : EditorIntent

    sealed interface Attachment : EditorIntent

    sealed interface Card : EditorIntent

    sealed interface ChartPicking : EditorIntent

    sealed interface Piece : EditorIntent

    data object OnCloseDeleted : Note

    data class OnHandOver(val done: CompletableDeferred<Unit>) : Note

    /** False when some of it is only in memory. */
    data class OnFlushRequest(val done: CompletableDeferred<Boolean> = CompletableDeferred()) :
        Note,
        FeedIntent

    data class OnLinkClick(val link: ReadLink.Note, val inBackground: Boolean = false) : Navigation

    /** Also asks for focus as soon as the path opens, so typing goes on in the note just opened. */
    data class OnFocusRequest(val path: RelativePath? = null) : Navigation

    data class OnTaskToggle(val stateIndex: Int) : Edit

    data object OnTaskToggleShortcut : Edit

    data class OnFormat(val action: FormatAction) : Edit

    data object OnNoteLinkRequest : Edit

    data class OnNotePicked(val link: FormatAction.NoteLink) : Edit

    data object OnPickerDismissed : Edit

    data object OnLineComplete : Piece

    data object OnNoteEmbedRequest : Piece

    data class OnTagClick(val tag: String) : Navigation

    data object OnFindClose : Find

    data object OnFindNext : Find

    data object OnFindOpen : Find

    data object OnFindPrevious : Find

    data class OnFindQueryChange(val query: String) : Find

    data object OnFocusLost : Note

    data object OnKeepMine : Note

    data object OnLoadTheirs : Note

    /** Nothing is saved to the old place. */
    data class OnNoteMoved(val from: RelativePath, val to: RelativePath) : Note

    /** Unsaved edits get the same change instead of undoing it on the next save. */
    data class OnNoteRewritten(val path: RelativePath) : Note

    data class OnOpen(val path: RelativePath?) : Note

    data class OnListKey(val edit: TextEdit) : Edit

    data class OnTableEdit(val action: TableAction) : Edit

    data object OnTagRequest : Edit

    data object OnTemplateRequest : Edit

    data object OnBookmarkToggle : Navigation

    data object OnFolderReveal : Navigation

    data class OnTemplateInsert(val template: RelativePath) : Edit

    data object OnPaste : Attachment

    data class OnFilesDrop(val paths: List<String>) : Attachment

    data object OnAttachmentPick : Attachment

    data object OnChartInsert : ChartPicking

    data class OnChartPick(val path: RelativePath) : ChartPicking

    data class OnChartCreate(val name: String) : ChartPicking

    data object OnChartPickDismiss : ChartPicking

    data class OnAttachmentOpen(val path: RelativePath) : Attachment

    data class OnAttachmentLocate(val embed: Embed) : Attachment

    data object OnActionErrorDismiss : Attachment

    data class OnVideoToolAnswer(val isWanted: Boolean) : Attachment

    data object OnVideoCompressionCancel : Attachment

    data object OnCompressErrorDismiss : Attachment

    data object OnSourceModeToggle : Note

    data object OnRestore : Note

    data object OnRetryOpen : Note

    data object OnSaveShortcut : Note

    data class OnHeadingClick(val index: Int) : Navigation

    /** A passage only shown keeps its Markdown marks hidden and leaves the keyboard where it was. */
    data class OnRevealRequest(
        val path: RelativePath,
        val range: IntRange,
        val isShownOnly: Boolean = false
    ) : Navigation

    data class OnDayStep(val step: Int) : Navigation

    /** Ignored once [visit], the one it was typed in, is over. */
    data class OnTitleCommit(val name: String, val visit: Int) : Note

    data object OnTitleErrorDismiss : Note

    data object OnCardOpen : Card

    data object OnCardClose : Card

    data class OnCardEdit(val range: IntRange) : Card

    data class OnCardAdd(val question: String, val answer: String) : Card

    data class OnPieceAdd(val content: PieceContent) : Piece

    data class OnPieceEdit(val range: IntRange) : Piece

    data object OnPieceClose : Piece

    data class OnPieceSave(val content: PieceContent) : Piece

    data class OnLinkNotePick(val link: PieceContent.Link) : Piece

    data object OnLinkRemove : Piece

    data class OnEmbedResize(val range: IntRange, val width: Int?) : Piece

    data class OnCardRemove(val range: IntRange) : Piece
}
