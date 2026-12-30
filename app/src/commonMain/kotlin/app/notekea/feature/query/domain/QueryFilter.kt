package app.notekea.feature.query.domain

data class QueryFilter(
    val condition: QueryCondition,
    val property: String = "",
    val value: String = ""
) {
    /** "is" with an empty value is whole: it keeps the notes that have the property. */
    val isWhole: Boolean
        get() {
            val isNamed = !condition.needsProperty || property.isNotBlank()
            val isValued =
                !condition.needsValue || condition == QueryCondition.IS || value.isNotBlank()
            return isNamed && isValued
        }
}
