package app.notekea.query.data

import com.ghost.serialization.annotations.GhostSerialization

/** One filter, its condition as the query tab writes it. */
@GhostSerialization
data class QueryFilterJson(
    val property: String = "",
    val condition: String = "",
    val value: String = ""
)
