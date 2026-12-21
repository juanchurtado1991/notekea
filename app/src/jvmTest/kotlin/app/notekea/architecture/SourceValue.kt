package app.notekea.architecture

/**
 * What an expression holds once read: one text, or the elements of a collection (`listOf("- ", "* ")`); a
 * constant trusted as a value's own separator too ([ReadShapes.isTrustedSeparator]).
 */
internal data class SourceValue(
    val texts: List<String>,
    val isCollection: Boolean = false,
    val isSeparator: Boolean = false
)
