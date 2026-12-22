package app.notekea.editor.domain

/** A note's whole unsaved [text], and the file's text it was typed over ([basedOn]). */
data class UnsavedDraft(
    val text: String,
    val basedOn: String?
)
