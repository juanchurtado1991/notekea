package app.notekea.chat.domain.frame

/**
 * An entry of a note: its [line] as written, trimmed and whole, and the headings it is under ([section], the outermost
 * first), which tell it from the same line in another part of the note.
 */
data class FrameEntry(val line: String, val section: String = "") {
    /** The line with the headings it is under, as the same one is told apart in another part of the note. */
    val label: String get() = if (section.isEmpty()) line else "$line ($section)"
}
