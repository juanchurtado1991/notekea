package app.notekea.feature.chat.domain.tools.lookup

data class PagePassage(
    val address: String,
    val headings: List<String>,
    val text: String,
    val start: Int
) {
    val place: String
        get() {
            val under = headings.joinToString(" › ")
            return if (under.isEmpty()) address else "$address, under \"$under\""
        }
}
