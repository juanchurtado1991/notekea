package app.notekea.autotest.cases.m3

import app.notekea.feature.chat.domain.language.SpokenLanguage

/** A clause only naming a language counts as that language, so it takes more clauses than any other to win. */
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
