package app.notekea.core.notes.domain

/**
 * [start] until [end] becomes [replacement], then [selectionStart] until [selectionEnd] (in the new text) is selected;
 * one step to undo.
 */
data class TextEdit(
    val start: Int,
    val end: Int,
    val replacement: String,
    val selectionStart: Int,
    val selectionEnd: Int
)
