package app.notekea.feature.chat.domain

import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.language.ReplyLines

class FakeReplyLines : ReplyLines {
    override suspend fun remembered(lines: String, language: ReplyLanguage): String =
        "I'll remember that: $lines. (${language.tag})"

    override suspend fun memoryFull(language: ReplyLanguage): String = "Memory full (${language.tag})"

    override suspend fun notFound(language: ReplyLanguage): String = "Not found (${language.tag})"

    override suspend fun personWithheld(language: ReplyLanguage): String = "Withheld (${language.tag})"

    override suspend fun webProblem(problem: WebSearchProblem, language: ReplyLanguage): String =
        "Web ${problem.name} (${language.tag})"

    override suspend fun whichOne(language: ReplyLanguage, isCut: Boolean): String =
        "Which one? (${language.tag})" + if (isCut) " There are more." else ""

    override suspend fun whichCountry(language: ReplyLanguage): String = "Which country? (${language.tag})"

    override suspend fun maySearch(language: ReplyLanguage): String = "May I search? (${language.tag})"

    override suspend fun anywhere(language: ReplyLanguage): String = "Anywhere (${language.tag})"
}
