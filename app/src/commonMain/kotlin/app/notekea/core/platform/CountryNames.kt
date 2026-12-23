package app.notekea.core.platform

/** The English name of the country of the ISO code [code], as the system knows it; null when no country has it. */
internal expect fun countryNameOf(code: String): String?
