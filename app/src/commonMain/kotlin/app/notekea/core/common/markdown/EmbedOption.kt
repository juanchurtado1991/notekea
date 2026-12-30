package app.notekea.core.common.markdown

data class EmbedOption(val caption: String?, val width: Int?) {
    companion object {
        fun ofWiki(option: String?): EmbedOption = of(MarkdownSyntax.LINK_LABEL_SEPARATOR + option.orEmpty())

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
