package app.notekea.chat.domain

import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines

/** The lines in English, each with the language it was asked in, or "app" for the app's. */
class FakeReplyLines : ReplyLines {
    override suspend fun remembered(lines: String, language: ReplyLanguage?): String =
        "I'll remember that: $lines. (${tagOf(language)})"

    override suspend fun memoryFull(language: ReplyLanguage?): String = "Memory full (${tagOf(language)})"

    override suspend fun notFound(language: ReplyLanguage?): String = "Not found (${tagOf(language)})"

    override suspend fun personWithheld(language: ReplyLanguage?): String = "Withheld (${tagOf(language)})"

    override suspend fun whichOne(language: ReplyLanguage?): String = "Which one? (${tagOf(language)})"

    override suspend fun whichCountry(language: ReplyLanguage?): String = "Which country? (${tagOf(language)})"

    override suspend fun anywhere(language: ReplyLanguage?): String = "Anywhere (${tagOf(language)})"

    private fun tagOf(language: ReplyLanguage?): String = language?.tag ?: "app"
}
