package app.notekea.query.domain

/** One test a note must pass: [property] is blank for a note's folder or tags. */
data class QueryFilter(
    val condition: QueryCondition,
    val property: String = "",
    val value: String = ""
) {
    /**
     * Whether it has the parts its test needs, so it is written and read back as it is. "is" with an empty value is
     * whole: it keeps the notes that have the property.
     */
    val isWhole: Boolean
        get() {
            val isNamed = !condition.needsProperty || property.isNotBlank()
            val isValued =
                !condition.needsValue || condition == QueryCondition.IS || value.isNotBlank()
            return isNamed && isValued
        }
}
