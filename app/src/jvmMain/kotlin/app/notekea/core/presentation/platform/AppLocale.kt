package app.notekea.core.presentation.platform

import app.notekea.core.platform.ComputerLocale
import app.notekea.core.preferences.domain.AppLanguage
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import java.util.Locale

/**
 * The language Notekea's own words are read in: the JVM's default locale, which Compose's resources read. The
 * computer's own is kept from startup ([ComputerLocale]), so [AppLanguage.SYSTEM] goes back to it.
 */
object AppLocale {
    private val system: Locale = ComputerLocale.value
    private val environments = mutableMapOf<String, ResourceEnvironment>()

    @Synchronized
    fun apply(language: AppLanguage) {
        val locale = localeOf(language)
        if (Locale.getDefault() != locale) Locale.setDefault(locale)
    }

    /**
     * The strings of the language [tag] while the app is in another. Compose makes an environment from the default
     * locale alone, so that locale is set for the moment it takes, once per language, and put back.
     */
    @Synchronized
    fun resourcesOf(tag: String): ResourceEnvironment = environments.getOrPut(tag) {
        val current = Locale.getDefault()

        try {
            Locale.setDefault(Locale.forLanguageTag(tag))
            getSystemResourceEnvironment()
        } finally {
            Locale.setDefault(current)
        }
    }

    private fun localeOf(language: AppLanguage): Locale = when (language) {
        AppLanguage.SYSTEM -> system
        else -> Locale.forLanguageTag(language.id)
    }
}
