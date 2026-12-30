package app.notekea.core.platform

import java.util.Locale

// Kosovo's code is in use but is not in ISO's list.
private const val KOSOVO = "XK"
private val countries: Set<String> = Locale.getISOCountries().toSet() + KOSOVO

internal actual fun countryNameOf(code: String): String? = code
    .takeIf { it in countries }
    ?.let { Locale.Builder().setRegion(it).build() }
    ?.getDisplayCountry(Locale.ENGLISH)
