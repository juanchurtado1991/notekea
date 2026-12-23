package app.notekea.editor.domain

import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * Whether a copied image is only a picture of the copied text, as a spreadsheet gives of its cells: the text comes with
 * it, plain and formatted. A browser's image comes formatted too, but with no words of its own, at most its address: one
 * word that opens with a scheme (`https:`, `data:`, `blob:`).
 */
object PicturedText {
    fun isIt(isFormatted: Boolean, plainText: () -> String?): Boolean {
        if (!isFormatted) return false
        val text = plainText()?.trim().orEmpty()
        val isAddress = MarkdownPatterns.SCHEME.containsMatchIn(text) && text.none { it.isWhitespace() }
        return text.isNotEmpty() && !isAddress
    }
}
