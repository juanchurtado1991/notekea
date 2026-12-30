package app.notekea.feature.query.domain

import app.notekea.core.common.StringPatterns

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
        fun of(text: String): QueryCondition? {
            val words = wordsOf(text)
            return entries.firstOrNull { it.written == words }
        }

        fun wordsOf(text: String): String = text.trim().lowercase().replace(StringPatterns.WHITESPACE, " ")
    }
}
