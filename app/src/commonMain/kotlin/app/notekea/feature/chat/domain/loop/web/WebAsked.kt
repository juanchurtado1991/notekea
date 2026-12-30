package app.notekea.feature.chat.domain.loop.web

import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.feature.chat.domain.actions.UrlsNamed
import app.notekea.feature.chat.domain.frame.FrameWords
import app.notekea.feature.chat.domain.turn.TurnTask

internal object WebAsked {
    fun pagesOf(task: TurnTask): List<String> {
        val newest = task.newest
        val under = newest.pages.ifEmpty { listedIn(newest.said) }
        return (UrlsNamed.writtenIn(task.words) + under).distinct()
    }

    private fun listedIn(said: String): List<String> = said
        .substringAfterLast("\n\n", "")
        .lines()
        .filter { it.isNotBlank() }
        .takeIf { lines -> lines.all { isListed(it) } }
        .orEmpty()
        .map { it.trim() }

    fun names(title: String, task: TurnTask): Boolean {
        val said = FrameWords.of(task.text.replace(MarkdownPatterns.WEB_ADDRESS, " "))

        return FrameWords.of(text = title).any { FrameWords.holds(said, it) }
    }

    fun isOnePageGiven(task: TurnTask): Boolean {
        val own = task
            .words
            .lines()
            .filterNot { isListed(it) }
            .flatMap { UrlsNamed.writtenIn(it) }

        return own.size == 1
    }

    private fun isListed(line: String): Boolean = UrlsNamed.writtenIn(text = line).singleOrNull() == line.trim()
}
