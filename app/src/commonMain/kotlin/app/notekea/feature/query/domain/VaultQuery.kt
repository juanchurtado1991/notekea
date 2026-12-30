package app.notekea.feature.query.domain

data class VaultQuery(
    val filters: List<QueryFilter> = emptyList(),
    val sort: QuerySort? = null,
    val columns: List<String>? = null
) {
    val properties: List<String>
        get() {
            val tested = filters.map { it.property }.filter { it.isNotEmpty() }
            return (tested + listOfNotNull(sort?.property) + columns.orEmpty()).distinct()
        }

    val shownColumns: List<String>
        get() = columns ?: properties
}
