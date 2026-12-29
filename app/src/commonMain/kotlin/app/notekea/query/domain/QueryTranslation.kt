package app.notekea.query.domain

/** What a request in plain words became: a [Query] to run and show, or why it could not be one. */
sealed interface QueryTranslation {
    data class Query(val query: VaultQuery) : QueryTranslation

    sealed interface Failure : QueryTranslation

    /** It names a property the vault does not have; [suggestions] are the closest the vault has. */
    data class UnknownProperty(
        val property: String,
        val suggestions: List<String>
    ) : Failure

    /** It names a folder the vault does not have; [suggestions] are the closest folders. */
    data class UnknownFolder(
        val folder: String,
        val suggestions: List<String>
    ) : Failure

    /** It names a tag no note has; [suggestions] are the closest tags, and [query] the request read all the same. */
    data class UnknownTag(
        val tag: String,
        val suggestions: List<String>,
        val query: VaultQuery
    ) : Failure

    /** No chat model is in use to read the request. */
    data object NoModel : Failure

    /** The model failed, or wrote no query. */
    data object Failed : Failure
}
