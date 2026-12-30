package app.notekea.feature.chat.domain.frame

data class FrameEntry(val line: String, val section: String = "") {
    val label: String get() = if (section.isEmpty()) line else "$line ($section)"
}
