package app.notekea.core.common.time

class DateShape internal constructor(private val regex: Regex) {
    fun fits(text: String): Boolean = regex.matches(MomentFormat.keyOf(text))
}
