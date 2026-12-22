package app.notekea.clips.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * Prompt to write notes about a clipped article: the article cut to what the model can read, and a summary plus key
 * points under short headings, in its language, only what it says.
 */
object ClipPrompt {
    private const val MAX_ARTICLE_CHARS = 9_000

    private const val INSTRUCTIONS =
        "You write notes about a web article for a notes app. Start with one sentence saying what the article is " +
            "about. Then give its key points as short bulleted lists under two to four '## ' headings. Write in " +
            "the article's language. Say only what the article says: no opinions, no facts from elsewhere, no " +
            "links. Between 80 and 350 words, fewer for a short article. Write Markdown and nothing else."

    fun messages(article: Article): List<ChatMessage> = listOf(
        ChatMessage(ChatRole.SYSTEM, INSTRUCTIONS),
        ChatMessage(
            ChatRole.USER,
            "Title: ${article.title}\n\n${article.text.take(MAX_ARTICLE_CHARS)}"
        )
    )
}
