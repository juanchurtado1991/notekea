package app.notekea.chat.domain.tools

/**
 * What a tool found, as the model reads it next ([forModel]), and what the tool knows of it, so no one reads it back
 * from the text; an error is a result too, written so the next call can correct it.
 */
data class ToolResult(
    val forModel: String,
    // Whether it looked and found nothing.
    val isEmpty: Boolean = false,
    // Whether it is told once: the same tool may be called next, and does as it is asked.
    val isOnce: Boolean = false,
    // The figure the app worked out, with what it is of: "4500 + 300 = 4800".
    val worked: String? = null,
    // The names of the notes it shows the text of.
    val notes: List<String> = emptyList(),
    // What it ends on of notes not read: a few lines of each, no proof of what the whole says.
    val beside: String = "",
    // The figures it worked with whose mark nothing in their note explains, with how it read each: "1.250 = 1250".
    val assumed: List<String> = emptyList()
) {
    /** What it says of what was read alone, without [beside]. */
    val own: String get() = forModel.removeSuffix(beside)
}
