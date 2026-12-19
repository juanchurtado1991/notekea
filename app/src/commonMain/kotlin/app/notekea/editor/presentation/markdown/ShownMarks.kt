package app.notekea.editor.presentation.markdown

/** Which marks of its text the editor's field shows. */
enum class ShownMarks {
    /** All of them, in Source and in a card, whose text is not seen. */
    WRITTEN,

    /** None: the text reads as it does drawn. */
    HIDDEN,

    /** None, in a table's cell, where a `- ` or a `# ` is text. */
    HIDDEN_IN_CELL
}
