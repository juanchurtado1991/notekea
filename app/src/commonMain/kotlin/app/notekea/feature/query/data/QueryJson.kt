package app.notekea.feature.query.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class QueryJson(
    val filters: List<QueryFilterJson> = emptyList(),
    val sort: String? = null,
    val descending: Boolean = false
)
