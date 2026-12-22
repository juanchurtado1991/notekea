package app.notekea.chat.domain.tools.reading

/**
 * A part of a text under one [heading], its subheadings included; [level] is 1 for `#`, and the part before the first
 * heading has level 0 and no heading.
 */
data class OutlinePart(
    val heading: String,
    val level: Int,
    val start: Int,
    val end: Int
) {
    fun textIn(text: String): String = text.substring(start, end).trim()
}
