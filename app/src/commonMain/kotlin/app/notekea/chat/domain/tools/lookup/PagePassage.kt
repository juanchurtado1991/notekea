package app.notekea.chat.domain.tools.lookup

/**
 * A part of a page a turn read, in the page's own words ([text]): the page's [address], the [headings] the part is
 * under, outermost first, and where in the page it [start]s.
 */
data class PagePassage(
    val address: String,
    val headings: List<String>,
    val text: String,
    val start: Int
) {
    /** Where the part is, as the model is told: its page and, when it has them, the headings it is under. */
    val place: String
        get() {
            val under = headings.joinToString(separator = " › ")
            return if (under.isEmpty()) address else "$address, under \"$under\""
        }
}
