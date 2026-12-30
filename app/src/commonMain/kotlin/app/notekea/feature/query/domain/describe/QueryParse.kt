package app.notekea.feature.query.domain.describe

import app.notekea.feature.query.domain.QueryProblem
import app.notekea.feature.query.domain.VaultQuery

sealed interface QueryParse {
    data class Valid(val query: VaultQuery) : QueryParse

    data class Invalid(val line: Int, val problem: QueryProblem) : QueryParse
}
