package app.notekea.editor.domain

import app.notekea.core.domain.markdown.WebAddress

/**
 * Whether a copied image is only a picture of the copied text, as a spreadsheet gives of its cells: the text comes with
 * it, plain and formatted. A browser's image comes formatted too, but with no words of its own, at most its address.
 */
object PicturedText {
    fun isIt(isFormatted: Boolean, plainText: () -> String?): Boolean {
        if (!isFormatted) return false
        val text = plainText()?.trim().orEmpty()
        return text.isNotEmpty() && !WebAddress.BARE.matches(text)
    }
}
