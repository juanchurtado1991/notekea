package app.notekea.feature.query.domain.describe

import app.notekea.feature.query.domain.VaultQuery

sealed interface QueryTranslation {
    data class Query(val query: VaultQuery) : QueryTranslation

    sealed interface Failure : QueryTranslation

    data class UnknownProperty(val property: String, val suggestions: List<String>) : Failure

    data class UnknownFolder(val folder: String, val suggestions: List<String>) : Failure

    data class UnknownTag(
        val tag: String,
        val suggestions: List<String>,
        val query: VaultQuery
    ) : Failure

    data object NoModel : Failure

    data object NotEnoughMemory : Failure

    data object ModelTooLarge : Failure

    data object Failed : Failure
}
