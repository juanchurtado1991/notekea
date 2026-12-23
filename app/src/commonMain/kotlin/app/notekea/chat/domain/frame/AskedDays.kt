package app.notekea.chat.domain.frame

/** The day a request is made on, [today] as `2026-12-22`, and the [named] ones it names, as codes (`DayCode`). */
data class AskedDays(val today: String?, val named: List<String> = emptyList())
