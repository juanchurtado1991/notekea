package app.notekea.query.domain

sealed interface QueryParse {
    data class Valid(val query: VaultQuery) : QueryParse

    data class Invalid(val line: Int, val problem: QueryProblem) : QueryParse
}
