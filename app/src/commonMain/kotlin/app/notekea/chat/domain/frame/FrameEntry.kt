package app.notekea.chat.domain.frame

/**
 * An entry of a note: its [line] as written, trimmed and whole, and the headings it is under ([section], the outermost
 * first), which tell it from the same line in another part of the note.
 */
data class FrameEntry(val line: String, val section: String = "")
