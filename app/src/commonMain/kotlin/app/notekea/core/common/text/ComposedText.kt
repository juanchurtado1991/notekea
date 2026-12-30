package app.notekea.core.common.text

private const val FIRST_COMBINING_MARK = '\u0300'

/** A disk may hold "Café" as `e` plus a separate accent, which equals nothing typed; this composes it (NFC). */
fun String.composed(): String = if (none { it >= FIRST_COMBINING_MARK }) this else normalizedNfc(this)

internal expect fun normalizedNfc(text: String): String

internal expect fun decomposed(text: String): String
