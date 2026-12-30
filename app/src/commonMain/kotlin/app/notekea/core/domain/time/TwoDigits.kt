package app.notekea.core.domain.time

import app.notekea.core.domain.StringPatterns

fun Int.twoDigits(): String = toString().padStart(2, StringPatterns.ZERO_CHAR)
