package app.notekea.editor.domain

/**
 * Whether a copied image is only a picture of the copied text, as a spreadsheet gives of its cells: the text comes with
 * it, plain and formatted. A browser's image comes formatted too, but with no words of its own, at most its address: one
 * word that opens as one does (`https://`, `data:`, `blob:`), as a cell may hold `Total:`.
 */
object PicturedText {
    fun isIt(isFormatted: Boolean, plainText: () -> String?): Boolean {
        if (!isFormatted) return false
        val text = plainText()?.trim().orEmpty()
        val isAddress = ADDRESS.containsMatchIn(text) && text.none { it.isWhitespace() }
        return text.isNotEmpty() && !isAddress
    }

    private val ADDRESS = Regex("^(?:[a-z][a-z0-9+.-]*://|data:|blob:)", RegexOption.IGNORE_CASE)
}
