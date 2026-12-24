package app.notekea.chat.presentation

import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.core.presentation.platform.stringIn
import app.notekea.resources.Res
import app.notekea.resources.chat_country_anywhere
import app.notekea.resources.chat_memory_full
import app.notekea.resources.chat_not_found
import app.notekea.resources.chat_person_withheld
import app.notekea.resources.chat_remembered
import app.notekea.resources.chat_which_country
import app.notekea.resources.chat_which_one
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/** [ReplyLines] from the app's string resources. */
class ResourceReplyLines : ReplyLines {
    override suspend fun remembered(lines: String, language: ReplyLanguage?): String =
        lineIn(Res.string.chat_remembered, listOf(lines), language)

    override suspend fun memoryFull(language: ReplyLanguage?): String =
        lineIn(Res.string.chat_memory_full, emptyList(), language)

    override suspend fun notFound(language: ReplyLanguage?): String =
        lineIn(Res.string.chat_not_found, emptyList(), language)

    override suspend fun personWithheld(language: ReplyLanguage?): String =
        lineIn(Res.string.chat_person_withheld, emptyList(), language)

    override suspend fun whichOne(language: ReplyLanguage?): String =
        lineIn(Res.string.chat_which_one, emptyList(), language)

    override suspend fun whichCountry(language: ReplyLanguage?): String =
        lineIn(Res.string.chat_which_country, emptyList(), language)

    override suspend fun anywhere(language: ReplyLanguage?): String =
        lineIn(Res.string.chat_country_anywhere, emptyList(), language)

    private suspend fun lineIn(line: StringResource, arguments: List<String>, language: ReplyLanguage?): String {
        val written = arguments.toTypedArray()
        return language?.let { stringIn(it.tag, line, *written) } ?: getString(line, *written)
    }
}
