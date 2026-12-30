package app.notekea.feature.query.domain

data class QueryResult(
    val rows: List<QueryRow> = emptyList(),
    val columns: List<String> = emptyList(),
    val unknown: List<String> = emptyList(),
    val total: Int = 0
)
