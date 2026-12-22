package app.notekea.editor.presentation.find

/** Find in note while its bar is open; [current] is an index into [matches], or null when there is none. */
data class FindState(
    val query: String = "",
    val matches: List<IntRange> = emptyList(),
    val current: Int? = null
)
