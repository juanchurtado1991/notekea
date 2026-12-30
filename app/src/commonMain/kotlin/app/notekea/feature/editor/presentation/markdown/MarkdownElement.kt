package app.notekea.feature.editor.presentation.markdown

data class MarkdownElement(
    val kind: HighlightKind,
    val start: Int,
    val contentStart: Int,
    val contentEnd: Int,
    val end: Int,
    val isEmbed: Boolean = false,
    val isFile: Boolean = false
) {
    val isLink: Boolean get() = kind == HighlightKind.LINK || kind == HighlightKind.WIKI_LINK

    val isUnseen: Boolean get() = kind == HighlightKind.TAG

    val isLeftWhole: Boolean get() = isLink || isUnseen

    val opening: IntRange get() = start until contentStart

    val closing: IntRange get() = contentEnd until end

    fun movedBy(offset: Int): MarkdownElement = copy(
        start = start + offset,
        contentStart = contentStart + offset,
        contentEnd = contentEnd + offset,
        end = end + offset
    )
}
