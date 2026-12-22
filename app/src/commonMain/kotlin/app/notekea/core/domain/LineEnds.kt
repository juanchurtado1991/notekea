package app.notekea.core.domain

/** The line ending a note is written with: Windows' where it has one, else a line feed. */
internal object LineEnds {
    /** What a line of Windows' ends with once its line feed is split off. */
    const val RETURN = "\r"
    private val ANY = Regex("\\r?\\n")

    fun of(note: String): String =
        if (StringPatterns.WINDOWS_NEW_LINE in note) StringPatterns.WINDOWS_NEW_LINE else StringPatterns.NEW_LINE

    fun withEnds(text: String, end: String): String = text.replace(ANY, end)
}
