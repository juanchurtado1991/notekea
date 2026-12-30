package app.notekea.feature.editor.domain.blocks

import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.WebAddress

sealed interface PieceContent {
    data class Code(val language: String, val text: String) : PieceContent

    data class Query(val text: String) : PieceContent

    data class Link(
        val text: String,
        val address: String,
        val isNote: Boolean
    ) : PieceContent {
        val isInVault: Boolean
            get() = isNote || (address.isNotBlank() && !MarkdownPatterns.SCHEME.containsMatchIn(address))

        val hasButton: Boolean get() = isNote || WebAddress.isEditable(address, text)
    }

    data class Title(val title: String, val address: String) : PieceContent
}
