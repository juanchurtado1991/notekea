package app.notekea.architecture

/** What an expression holds once read: one text, or the elements of a collection (`listOf("- ", "* ")`). */
internal data class SourceValue(
    val texts: List<String>,
    val isCollection: Boolean = false
)
