package app.notekea.core.common.time

import app.notekea.core.common.StringPatterns

fun Int.twoDigits(): String = toString().padStart(2, StringPatterns.ZERO_CHAR)
