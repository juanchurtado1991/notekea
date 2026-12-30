package app.notekea.feature.editor.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.properties.PropertyPreferences
import app.notekea.core.notes.domain.text.OutlineHeading
import app.notekea.feature.editor.domain.attachments.CompressError
import app.notekea.feature.editor.presentation.attachments.AttachmentView
import app.notekea.feature.editor.presentation.find.FindState
import app.notekea.feature.editor.presentation.noteinfo.NoteInfo

/** The text lives in the ViewModel's buffer, so a keystroke does not copy the whole note. */
data class EditorState(
    val notePath: RelativePath? = null,
    val isLoading: Boolean = false,
    val loadError: NotesError? = null,
    val saveStatus: SaveStatus = SaveStatus.NONE,
    val saveError: NotesError? = null,
    val hasReadingFailed: Boolean = false,
    val conflict: EditorConflict? = null,
    val isDeleted: Boolean = false,
    val titleError: NotesError? = null,
    val find: FindState? = null,
    val isSourceMode: Boolean = false,
    val isRevealing: Boolean = false,
    val attachments: List<AttachmentView> = emptyList(),
    val actionError: NotesError? = null,
    val videoToolRequest: VideoToolRequest? = null,
    val videoCompression: VideoCompression? = null,
    val compressError: CompressError? = null,
    val outline: List<OutlineHeading> = emptyList(),
    val properties: FrontmatterContent = FrontmatterContent.None,
    val propertiesSource: String = "",
    val isSourceShown: Boolean = false,
    val today: CalendarDate? = null,
    val propertyPreferences: PropertyPreferences = PropertyPreferences(),
    val info: NoteInfo = NoteInfo(),
    val bodyStartLine: Int = 0,
    val pieceDraft: PieceDraft? = null,
    val cardDraft: CardDraft? = null,
    val chartPick: ChartPick? = null,
    val pickerPurpose: PickerPurpose? = null,
    val isDeck: Boolean = false,
    val visit: Int = 0
) {
    val propertyChoices: PropertyChoices
        get() = PropertyChoices(
            (properties as? FrontmatterContent.Properties)
                ?.properties
                .orEmpty()
                .map(NoteProperty::key),
            propertyPreferences.custom
        )

    val isEditable: Boolean get() =
        notePath != null &&
            !isLoading &&
            loadError == null

    val hasConflict: Boolean get() = conflict != null

    val isSaveBlocked: Boolean get() = hasConflict || isDeleted

    fun isOpen(path: RelativePath): Boolean = notePath == path && isEditable
}
