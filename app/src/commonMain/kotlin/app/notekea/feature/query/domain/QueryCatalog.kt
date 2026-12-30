package app.notekea.feature.query.domain

data class QueryCatalog(
    val keys: List<QueryKey> = emptyList(),
    val folders: List<String> = emptyList(),
    val tags: List<String> = emptyList()
)
