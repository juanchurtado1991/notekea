package app.notekea.core.domain.time

import app.notekea.core.domain.StringPatterns

/** The number written with two digits at least, as dates and times are: `7` is `07`, `2026` stays `2026`. */
fun Int.twoDigits(): String = toString().padStart(length = 2, padChar = StringPatterns.ZERO_CHAR)
