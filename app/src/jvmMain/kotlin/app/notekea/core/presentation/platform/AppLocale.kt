package app.notekea.core.presentation.platform

import app.notekea.core.platform.ComputerLocale
import app.notekea.core.preferences.domain.AppLanguage
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import java.util.Locale

object AppLocale {
    private val system: Locale = ComputerLocale.value
    private val environments = mutableMapOf<String, ResourceEnvironment>()

    @Synchronized
    fun apply(language: AppLanguage) {
        val locale = localeOf(language)
        if (Locale.getDefault() != locale) Locale.setDefault(locale)
    }

    /** Compose builds an environment only from the default locale, so it is set briefly and put back. */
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
