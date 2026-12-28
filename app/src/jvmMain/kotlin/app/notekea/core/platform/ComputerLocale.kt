package app.notekea.core.platform

import java.util.Locale

/**
 * The language and country the computer is in. The JVM's default locale is only that until the app takes a language of
 * its own, which replaces it: whoever replaces it reads this first, so it is kept whoever asks for it and when.
 */
internal object ComputerLocale {
    val value: Locale = Locale.getDefault()
}
