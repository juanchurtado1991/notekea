package app.notekea.chat.domain.turn

/** [texts] as entries of what a turn found, of [origin]: a tool's results unless said. */
internal fun foundOf(vararg texts: String, origin: FoundOrigin = FoundOrigin.RESULT): List<Found> =
    texts.map { Found(text = it, origin = origin) }
