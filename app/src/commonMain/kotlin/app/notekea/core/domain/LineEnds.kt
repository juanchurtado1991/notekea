package app.notekea.core.domain

internal object LineEnds {
    const val RETURN = "\r"
    private val ANY = Regex("\\r?\\n")

    fun of(note: String): String =
        if (StringPatterns.WINDOWS_NEW_LINE in note) StringPatterns.WINDOWS_NEW_LINE else StringPatterns.NEW_LINE

    fun withEnds(text: String, end: String): String = text.replace(ANY, end)
}
