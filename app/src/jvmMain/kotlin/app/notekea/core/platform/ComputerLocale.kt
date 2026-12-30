package app.notekea.core.platform

import java.util.Locale

/** Read before the app replaces the JVM default locale, which until then is the computer's. */
internal object ComputerLocale {
    val value: Locale = Locale.getDefault()
}
