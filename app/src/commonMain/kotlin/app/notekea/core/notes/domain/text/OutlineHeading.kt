package app.notekea.core.notes.domain.text

data class OutlineHeading(
    val level: Int,
    val text: String,
    val offset: Int,
    val depth: Int
)
