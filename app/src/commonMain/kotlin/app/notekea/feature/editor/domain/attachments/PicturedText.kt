package app.notekea.feature.editor.domain.attachments

/** Spreadsheets add a picture of copied cells; a browser image has no words of its own, at most its address. */
object PicturedText {
    fun isIt(isFormatted: Boolean, plainText: () -> String?): Boolean {
        if (!isFormatted) return false
        val text = plainText()?.trim().orEmpty()
        val isAddress = ADDRESS.containsMatchIn(text) && text.none { it.isWhitespace() }
        return text.isNotEmpty() && !isAddress
    }

    private val ADDRESS = Regex("^(?:[a-z][a-z0-9+.-]*://|data:|blob:)", RegexOption.IGNORE_CASE)
}
