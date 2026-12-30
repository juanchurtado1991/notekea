package app.notekea.feature.editor.presentation.find

data class FindState(
    val query: String = "",
    val matches: List<IntRange> = emptyList(),
    val current: Int? = null
)
