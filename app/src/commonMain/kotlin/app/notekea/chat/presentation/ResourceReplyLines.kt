package app.notekea.chat.presentation

import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.presentation.model.line
import app.notekea.core.presentation.platform.stringIn
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.resources.Res
import app.notekea.resources.chat_country_anywhere
import app.notekea.resources.chat_may_search
import app.notekea.resources.chat_memory_full
import app.notekea.resources.chat_not_found
import app.notekea.resources.chat_person_withheld
import app.notekea.resources.chat_remembered
import app.notekea.resources.chat_which_country
import app.notekea.resources.chat_which_one
import app.notekea.resources.chat_which_one_cut

/** [ReplyLines] from the app's string resources. */
class ResourceReplyLines : ReplyLines {
    override suspend fun remembered(lines: String, language: ReplyLanguage): String =
        stringIn(language.tag, Res.string.chat_remembered, lines)

    override suspend fun memoryFull(language: ReplyLanguage): String =
        stringIn(language.tag, Res.string.chat_memory_full)

    override suspend fun notFound(language: ReplyLanguage): String = stringIn(language.tag, Res.string.chat_not_found)

    override suspend fun personWithheld(language: ReplyLanguage): String =
        stringIn(language.tag, Res.string.chat_person_withheld)

    override suspend fun webProblem(problem: WebSearchProblem, language: ReplyLanguage): String =
        stringIn(language.tag, problem.line)

    override suspend fun whichOne(language: ReplyLanguage, isCut: Boolean): String =
        stringIn(language.tag, if (isCut) Res.string.chat_which_one_cut else Res.string.chat_which_one)

    override suspend fun whichCountry(language: ReplyLanguage): String =
        stringIn(language.tag, Res.string.chat_which_country)

    override suspend fun maySearch(language: ReplyLanguage): String = stringIn(language.tag, Res.string.chat_may_search)

    override suspend fun anywhere(language: ReplyLanguage): String =
        stringIn(language.tag, Res.string.chat_country_anywhere)
}
