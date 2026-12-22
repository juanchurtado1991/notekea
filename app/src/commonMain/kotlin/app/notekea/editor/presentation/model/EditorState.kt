package app.notekea.editor.presentation.model

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.editor.domain.CompressError
import app.notekea.editor.presentation.attachments.AttachmentView
import app.notekea.editor.presentation.find.FindState
import app.notekea.editor.presentation.noteinfo.NoteInfo

/**
 * State of the note editor. The text lives in the ViewModel's text buffer, which the field edits directly, so a
 * keystroke does not copy the whole note. Autosave waits while a [conflict] or [isDeleted] is shown; [bodyStartLine]
 * counts the frontmatter's lines.
 */
data class EditorState(
    val notePath: RelativePath? = null,
    val isLoading: Boolean = false,
    val loadError: NotesError? = null,
    val saveStatus: SaveStatus = SaveStatus.NONE,
    val saveError: NotesError? = null,
    val conflict: EditorConflict? = null,
    val isDeleted: Boolean = false,
    val titleError: NotesError? = null,
    val find: FindState? = null,
    val isSourceMode: Boolean = false,
    val isRevealing: Boolean = false,
    val attachments: List<AttachmentView> = emptyList(),
    val actionError: NotesError? = null,
    val videoCompression: VideoCompression? = null,
    val compressError: CompressError? = null,
    val outline: List<OutlineHeading> = emptyList(),
    val properties: FrontmatterContent = FrontmatterContent.None,
    val propertiesSource: String = "",
    val isSourceShown: Boolean = false,
    val today: CalendarDate? = null,
    // The statuses the status property offers and the custom properties, from Settings → Properties.
    val propertyPreferences: PropertyPreferences = PropertyPreferences(),
    val info: NoteInfo = NoteInfo(),
    val bodyStartLine: Int = 0,
    val pieceDraft: PieceDraft? = null,
    val cardDraft: CardDraft? = null,
    val chartPick: ChartPick? = null,
    // What the note the quick switcher picks is for, while it is open for the editor.
    val pickerPurpose: PickerPurpose? = null,
    // A note tagged as a deck shows its study cards as cards.
    val isDeck: Boolean = false,
    // Counts the notes opened: what is typed in the title or a property belongs to one visit, a rename included.
    val visit: Int = 0
) {
    /** What "Add property" offers: the note's property names, as its frontmatter has them, and the custom ones. */
    val propertyChoices: PropertyChoices
        get() = PropertyChoices(
            (properties as? FrontmatterContent.Properties)
                ?.properties
                .orEmpty()
                .map(NoteProperty::key),
            propertyPreferences.custom
        )

    /** Whether the text can be changed now: a note is open and loaded, not failed. */
    val isEditable: Boolean get() =
        notePath != null &&
            !isLoading &&
            loadError == null

    val hasConflict: Boolean get() = conflict != null

    /** Whether nothing may be written until the user answers: the file changed outside, or is gone. */
    val isSaveBlocked: Boolean get() = hasConflict || isDeleted

    /** Whether [path] is the open note, loaded and editable. */
    fun isOpen(path: RelativePath): Boolean = notePath == path && isEditable
}
