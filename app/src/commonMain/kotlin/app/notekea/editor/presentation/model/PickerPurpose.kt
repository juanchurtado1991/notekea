package app.notekea.editor.presentation.model

/** What the note the quick switcher picks for the editor is for ([EditorIntent.OnNotePicked]). */
enum class PickerPurpose {
    /** A link to it, in place of the selection: the toolbar's Link to a note (`Mod+K`). */
    NOTE_LINK,

    /** The note shown inside this one: More › Embed a note. */
    NOTE_EMBED,

    /** The note the link in the piece dialog leads to; the dialog is back once it is picked. */
    PIECE_LINK
}
