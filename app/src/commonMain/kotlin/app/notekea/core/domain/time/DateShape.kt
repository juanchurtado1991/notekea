package app.notekea.core.domain.time

/** What a text has to look like to be a date in one format ([MomentFormat.shapeOf]), before it is read as one. */
class DateShape internal constructor(private val regex: Regex) {
    fun fits(text: String): Boolean = regex.matches(MomentFormat.keyOf(text))
}
