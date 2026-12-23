package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextEdit
import app.notekea.core.presentation.FeedIntent
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.LineCompletion
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.domain.TableAction
import app.notekea.editor.presentation.reading.ReadLink
import kotlinx.coroutines.CompletableDeferred

sealed interface EditorIntent {
    /** The note's text: tasks, formats, lists, tables, pickers and templates. */
    sealed interface Edit : EditorIntent

    sealed interface Find : EditorIntent

    /** The note itself: opening, saving, its file on the disk, its title and Source. */
    sealed interface Note : EditorIntent

    /** What leads elsewhere: links, tags, the bookmark, the folder, headings, days and focus. */
    sealed interface Navigation : EditorIntent

    /** Files: pasting, dropping, attaching, opening and locating them, and compressing videos. */
    sealed interface Attachment : EditorIntent

    /** A study card written by hand ([CardDraft]). */
    sealed interface Card : EditorIntent

    /** A chart put in the note: one of the vault's, or a new one named ([ChartPick]). */
    sealed interface ChartPicking : EditorIntent

    /** A piece of the note changed by its button or its menu instead of in the text ([PieceDraft]). */
    sealed interface Piece : EditorIntent

    /** The deleted note is closed instead of restored. */
    data object OnCloseDeleted : Note

    /** Another pane is about to open this note: [done] completes once this editor has saved what it holds. */
    data class OnHandOver(val done: CompletableDeferred<Unit>) : Note

    /**
     * The window or the pane closes: [done] completes once everything pending is saved, or kept if it could not be;
     * false when some of it is only in memory.
     */
    data class OnFlushRequest(val done: CompletableDeferred<Boolean> = CompletableDeferred()) :
        Note,
        FeedIntent

    /** A link to a note was clicked; with `Mod` held its tab opens [inBackground]. */
    data class OnLinkClick(
        val link: ReadLink.Note,
        val inBackground: Boolean = false
    ) : Navigation

    /**
     * Asks for the keyboard in the text of [path] (the open note when null) as soon as it is open, so typing goes on in
     * the note the quick switcher just opened.
     */
    data class OnFocusRequest(val path: RelativePath? = null) : Navigation

    /** A task's checkbox was clicked: the task at [stateIndex] of the text is checked or unchecked. */
    data class OnTaskToggle(val stateIndex: Int) : Edit

    /** `Mod+Enter`: the task on the cursor's line, if any, is checked or unchecked. */
    data object OnTaskToggleShortcut : Edit

    data class OnFormat(val action: FormatAction) : Edit

    /** `Mod+K`: the window lets the user pick the note to link. */
    data object OnNoteLinkRequest : Edit

    /** The quick switcher picked the note the editor asked for: [link] goes where its [PickerPurpose] says. */
    data class OnNotePicked(val link: FormatAction.NoteLink) : Edit

    /**
     * A picker the editor opened closed with nothing chosen: the dialog it came from is back, or the text gets the
     * keyboard and its selection back.
     */
    data object OnPickerDismissed : Edit

    /** Enter at the end of a line that starts an element ([LineCompletion]): it becomes the whole element. */
    data object OnLineComplete : Piece

    /** More › Embed a note: the window lets the user pick the note to show inside this one. */
    data object OnNoteEmbedRequest : Piece

    data class OnTagClick(val tag: String) : Navigation

    /** Esc in the find bar: close it, leaving the current match selected in the text. */
    data object OnFindClose : Find

    /** The next match, wrapping to the first after the last. */
    data object OnFindNext : Find

    /** Mod+F: open the find bar, which keeps the last query while the note stays open. */
    data object OnFindOpen : Find

    /** The previous match, wrapping to the last before the first. */
    data object OnFindPrevious : Find

    data class OnFindQueryChange(val query: String) : Find

    /** The text or the properties' source lost keyboard focus: save now. */
    data object OnFocusLost : Note

    /** Overwrite the outside change with the editor's text. */
    data object OnKeepMine : Note

    /** Drop the unsaved edits and show the text on disk. */
    data object OnLoadTheirs : Note

    /**
     * Notekea renamed or moved [from], a note or a folder, to [to]: the note open by then follows if it was there, and
     * nothing is saved to the old place.
     */
    data class OnNoteMoved(
        val from: RelativePath,
        val to: RelativePath
    ) : Note

    /** Notekea rewrote the note at [path]: unsaved edits get the same change instead of undoing it on the next save. */
    data class OnNoteRewritten(val path: RelativePath) : Note

    /** Open [path], saving the current note first; null closes the editor. */
    data class OnOpen(val path: RelativePath?) : Note

    /** Enter, Tab, Shift+Tab or Backspace in a list item or a quote: [edit] replaces what the key would have typed. */
    data class OnListKey(val edit: TextEdit) : Edit

    /** A table change from the cursor's cell: its bar, its menu, or a key that needs a new row. */
    data class OnTableEdit(val action: TableAction) : Edit

    data object OnTagRequest : Edit

    /** `Mod+T` or Insert template: the window opens the template picker, then sends a template. */
    data object OnTemplateRequest : Edit

    data object OnBookmarkToggle : Navigation

    data object OnFolderReveal : Navigation

    /** The [template] chosen in the picker: filled in and inserted at the cursor, or as the whole of an empty note. */
    data class OnTemplateInsert(val template: RelativePath) : Edit

    /** Mod+V in the text: a copied image is attached and embedded at the cursor, copied text is pasted. */
    data object OnPaste : Attachment

    /** Files dropped on the text, by their paths: each is attached and embedded at the cursor. */
    data class OnFilesDrop(val paths: List<String>) : Attachment

    /** A file chosen in the system's picker is attached and embedded at the cursor. */
    data object OnAttachmentPick : Attachment

    /** More › Chart: the vault's charts are offered, or a name for a new one asked. */
    data object OnChartInsert : ChartPicking

    /** The vault's chart at [path] is embedded where the cursor was. */
    data class OnChartPick(val path: RelativePath) : ChartPicking

    /** An empty chart named [name] is attached beside the note's files and embedded where the cursor was. */
    data class OnChartCreate(val name: String) : ChartPicking

    data object OnChartPickDismiss : ChartPicking

    data class OnAttachmentOpen(val path: RelativePath) : Attachment

    /** Locate… on a missing file: the file chosen in the picker takes the embed's place. */
    data class OnAttachmentLocate(val embed: Embed) : Attachment

    data object OnActionErrorDismiss : Attachment

    /** Cancels shrinking a video; the video is not attached. */
    data object OnVideoCompressionCancel : Attachment

    data object OnCompressErrorDismiss : Attachment

    /** Mod+E: toggle between the note as written and as it looks. */
    data object OnSourceModeToggle : Note

    /** Write the deleted note back with the editor's text. */
    data object OnRestore : Note

    data object OnRetryOpen : Note

    /** Mod+S: save at once instead of waiting for the autosave. */
    data object OnSaveShortcut : Note

    /** An outline heading was chosen: the editor goes to the [index]th heading. */
    data class OnHeadingClick(val index: Int) : Navigation

    /**
     * [range] of [path]'s body is selected once it is open. A passage only shown ([isShownOnly], a source cited in the
     * chat) keeps its Markdown marks hidden and leaves the keyboard where it was.
     */
    data class OnRevealRequest(
        val path: RelativePath,
        val range: IntRange,
        val isShownOnly: Boolean = false
    ) : Navigation

    /** The daily note before ([step] -1) or after ([step] 1) is opened. */
    data class OnDayStep(val step: Int) : Navigation

    /**
     * The title was confirmed with [name]: rename the note; the tree updates the links to it. Ignored once [visit], the
     * one it was typed in, is over.
     */
    data class OnTitleCommit(
        val name: String,
        val visit: Int
    ) : Note

    /** The title is being edited again after a refused name. */
    data object OnTitleErrorDismiss : Note

    /** More › Study card: its dialog opens with the selection as its answer. */
    data object OnCardOpen : Card

    data object OnCardClose : Card

    /** The study card whose line is at [range] of the text: its dialog opens with it. */
    data class OnCardEdit(val range: IntRange) : Card

    /** The card written: added at the note's end, or in place of the one being edited. */
    data class OnCardAdd(
        val question: String,
        val answer: String
    ) : Card

    /** The toolbar's Code block and Query: [content] is written in the dialog, then put where the cursor was. */
    data class OnPieceAdd(val content: PieceContent) : Piece

    /** Edit on the code, query, link or video title at [range] of the text: its dialog opens. */
    data class OnPieceEdit(val range: IntRange) : Piece

    data object OnPieceClose : Piece

    /** The piece's dialog saved: [content] replaces the piece, or goes where the cursor was when it is new. */
    data class OnPieceSave(val content: PieceContent) : Piece

    /** The note [link] leads to is looked for in the quick switcher; its current text is kept meanwhile. */
    data class OnLinkNotePick(val link: PieceContent.Link) : Piece

    /** The link being edited becomes the text it shows. */
    data object OnLinkRemove : Piece

    /** The embed at [range] asks for a [width] in dp, or for the image's own when null. */
    data class OnEmbedResize(
        val range: IntRange,
        val width: Int?
    ) : Piece

    /** The card leaves the note with its line; its file stays in the vault. */
    data class OnCardRemove(val range: IntRange) : Piece
}
