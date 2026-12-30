package app.notekea.query.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class QueryFilterJson(
    val property: String = "",
    val condition: String = "",
    val value: String = ""
)
