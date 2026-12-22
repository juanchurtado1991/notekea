package app.notekea.query.domain

/** One test a note must pass: [property] is blank for a note's folder or tags. */
data class QueryFilter(
    val condition: QueryCondition,
    val property: String = "",
    val value: String = ""
)
