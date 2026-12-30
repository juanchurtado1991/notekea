package app.notekea.feature.chat.domain.actions

data class FoundNotes(
    val columns: List<String> = emptyList(),
    val rows: List<FoundRow> = emptyList(),
    val query: String? = null,
    val isTasks: Boolean = false,
    val nearby: NearbyNotes? = null
)
