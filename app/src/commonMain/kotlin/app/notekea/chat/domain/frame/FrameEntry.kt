package app.notekea.chat.domain.frame

/**
 * A line of a note where it is: the [line] as written, trimmed and whole, and the headings it is under ([section], the
 * outermost first), which tell it from the same line in another part of the note. Any line may be one, a paragraph too;
 * the **entries** of a note are those a request can be about, its items and rows (`NoteEntries`).
 */
data class FrameEntry(val line: String, val section: String = "") {
    /** The line with the headings it is under, as the same one is told apart in another part of the note. */
    val label: String get() = if (section.isEmpty()) line else "$line ($section)"
}
