package app.notekea.core.platform

// Below it every character is its own composed form.
private const val FIRST_COMBINING_MARK = '\u0300'

/**
 * This text with each accent joined to its letter (Unicode NFC), as a keyboard types it: a disk may hold the name
 * "Café" as `e` and a separate accent, which is equal to nothing typed.
 */
fun String.composed(): String = if (none { it >= FIRST_COMBINING_MARK }) this else normalizedNfc(this)

internal expect fun normalizedNfc(text: String): String

/** This text with each accent apart from its letter (Unicode NFD). */
internal expect fun decomposed(text: String): String
