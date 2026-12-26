package app.notekea.autotest.cases.m3

import app.notekea.chat.domain.language.SpokenLanguage

/**
 * The language a reply is written in ("Spanish"), told clause by clause: one that only names a language ("Here it is in
 * Spanish") counts as that one's, so it takes more clauses than any other. Null when that tells none.
 */
internal object WrittenLanguage {
    private val CLAUSE_END = Regex("[.!?:;\\n]")

    fun of(text: String): String? {
        val told = text
            .split(CLAUSE_END)
            .mapNotNull { SpokenLanguage.of(it) }
            .groupingBy { it }
            .eachCount()

        val most = told.values.maxOrNull() ?: return SpokenLanguage.of(text.replace('\n', ' '))
        return told.filterValues { it == most }.keys.singleOrNull()
    }
}
