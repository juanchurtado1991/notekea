package app.notekea.feature.chat.domain.language

import app.notekea.core.web.domain.WebSearchProblem

interface ReplyLines {
    suspend fun remembered(lines: String, language: ReplyLanguage): String

    suspend fun memoryFull(language: ReplyLanguage): String

    suspend fun notFound(language: ReplyLanguage): String

    suspend fun personWithheld(language: ReplyLanguage): String

    suspend fun webProblem(problem: WebSearchProblem, language: ReplyLanguage): String

    suspend fun whichOne(language: ReplyLanguage, isCut: Boolean): String

    suspend fun whichCountry(language: ReplyLanguage): String

    suspend fun maySearch(language: ReplyLanguage): String

    suspend fun anywhere(language: ReplyLanguage): String
}
