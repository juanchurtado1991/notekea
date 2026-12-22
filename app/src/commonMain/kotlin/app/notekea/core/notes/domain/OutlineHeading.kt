package app.notekea.core.notes.domain

/**
 * [level] 1 to 6; [offset] where its line starts in the body; [depth] counts the earlier lower-level headings holding
 * it, so a `###` under a `#` is one step in.
 */
data class OutlineHeading(
    val level: Int,
    val text: String,
    val offset: Int,
    val depth: Int
)
