package app.notekea.core.notes.domain

data class OutlineHeading(
    val level: Int,
    val text: String,
    val offset: Int,
    val depth: Int
)
