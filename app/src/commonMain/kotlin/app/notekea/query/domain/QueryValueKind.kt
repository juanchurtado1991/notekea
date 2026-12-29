package app.notekea.query.domain

/** What a property holds across the vault, which says how it can be tested. */
enum class QueryValueKind(val conditions: List<QueryCondition>) {
    TEXT(listOf(QueryCondition.IS, QueryCondition.CONTAINS, QueryCondition.IS_EMPTY)),
    NUMBER(
        listOf(
            QueryCondition.IS,
            QueryCondition.MORE_THAN,
            QueryCondition.LESS_THAN,
            QueryCondition.AT_LEAST,
            QueryCondition.AT_MOST,
            QueryCondition.IS_EMPTY
        )
    ),
    DATE(
        listOf(
            QueryCondition.IS,
            QueryCondition.BEFORE,
            QueryCondition.AFTER,
            QueryCondition.IS_EMPTY
        )
    ),
    CHECKBOX(listOf(QueryCondition.IS, QueryCondition.IS_EMPTY))
}
