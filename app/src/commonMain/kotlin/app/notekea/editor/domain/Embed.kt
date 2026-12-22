package app.notekea.editor.domain

/**
 * A file shown inside a note: [target] as written (decoded for a Markdown link), [width] as asked (`|300`), [label] its
 * alt text or caption; [isOwnLine] means nothing else is on its line, so it can show as a block.
 */
data class Embed(
    val range: IntRange,
    val target: String,
    val kind: EmbedKind,
    val isOwnLine: Boolean,
    val label: String? = null,
    val width: Int? = null,
    val isNote: Boolean = false
)
