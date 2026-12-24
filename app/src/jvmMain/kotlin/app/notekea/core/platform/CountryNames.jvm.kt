package app.notekea.core.platform

import java.util.Locale

private val countries: Set<String> = Locale.getISOCountries().toSet()

// In English: the installers' runtime keeps no other language's names (jdk.localedata).
internal actual fun countryNameOf(code: String): String? = code
    .takeIf { it in countries }
    ?.let { Locale.Builder().setRegion(it).build() }
    ?.getDisplayCountry(Locale.ENGLISH)
