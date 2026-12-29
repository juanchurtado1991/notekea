package app.notekea.query.domain

import app.notekea.core.domain.StringPatterns

/**
 * How a [QueryFilter] tests a note, written as [written]. [IN_FOLDER] and [HAS_TAG] look at the note itself, the others
 * at a property.
 */
enum class QueryCondition(
    val written: String,
    val needsProperty: Boolean = true,
    val needsValue: Boolean = true
) {
    IS("is"),
    CONTAINS("contains"),
    MORE_THAN("more than"),
    LESS_THAN("less than"),
    AT_LEAST("at least"),
    AT_MOST("at most"),
    BEFORE("before"),
    AFTER("after"),
    IS_EMPTY("is empty", needsValue = false),
    IN_FOLDER("in folder", false),
    HAS_TAG("has tag", false);

    companion object {
        /** The condition written as [text], or null; case and the spaces between words do not count. */
        fun of(text: String): QueryCondition? {
            val words = wordsOf(text)
            return entries.firstOrNull { it.written == words }
        }

        /** [text] lowercase with one space between words: how a keyword is matched. */
        fun wordsOf(text: String): String = text.trim().lowercase().replace(
            StringPatterns.WHITESPACE,
            " "
        )
    }
}
