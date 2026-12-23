package app.notekea.core.domain.markdown

/** What an embed asks for besides its file: a [caption], a [width] at its end, or both (`The dough|300`). */
data class EmbedOption(
    val caption: String?,
    val width: Int?
) {
    companion object {
        /** Reads a wiki embed's [option], what follows its first `|`. */
        fun ofWiki(option: String?): EmbedOption = of(MarkdownSyntax.LINK_LABEL_SEPARATOR + option.orEmpty())

        /** Reads a Markdown embed's text, whose size always has a `|` before it. */
        fun of(text: String): EmbedOption {
            val size = MarkdownPatterns.EMBED_SIZE_AT_END.find(text)
            val caption = text.substring(0, size?.range?.first ?: text.length)

            return EmbedOption(
                caption.removePrefix(MarkdownSyntax.LINK_LABEL_SEPARATOR).ifBlank { null },
                size?.groupValues?.get(index = 1)?.toInt()
            )
        }
    }
}
