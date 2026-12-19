package app.notekea.editor.domain

import app.notekea.core.domain.markdown.WebAddress

/** What a person edits of a piece of a note apart from the text, without its Markdown marks ([PieceText]). */
sealed interface PieceContent {
    data class Code(
        val language: String,
        val text: String
    ) : PieceContent

    /** A query's YAML. */
    data class Query(val text: String) : PieceContent

    /** A link to [address]: a note of the vault when [isNote], as `[[address|text]]`, or a web address. */
    data class Link(
        val text: String,
        val address: String,
        val isNote: Boolean
    ) : PieceContent {
        /** Whether it leads to a note of the vault, a Markdown link's too: an address with no scheme (`https:`). */
        val isInVault: Boolean get() =
            isNote || (address.isNotBlank() && !SCHEME.containsMatchIn(input = address))

        /** Whether its button edits it: an address that is no web page's, and is all its text, is edited as text. */
        val hasButton: Boolean get() =
            isNote || WebAddress.isEditable(address = address, text = text)

        private companion object {
            val SCHEME = Regex(pattern = "^[A-Za-z][A-Za-z0-9+.-]*:")
        }
    }

    /** The title of a video embedded by its [address]. */
    data class Title(
        val title: String,
        val address: String
    ) : PieceContent
}
