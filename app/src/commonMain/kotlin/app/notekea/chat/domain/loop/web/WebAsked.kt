package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.actions.UrlsNamed
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.markdown.MarkdownPatterns

/** What a request asks of the web by what it writes: the pages whose address it writes. */
internal object WebAsked {
    /**
     * The pages [task] asks for: the addresses in the person's own words, and under them the sources they ticked or
     * listed alone. A file attached is not their words, so the addresses it names are not read.
     */
    fun pagesOf(task: TurnTask): List<String> {
        val newest = task.unanswered.newest
        val under = newest.pages.ifEmpty { listedIn(newest.said) }
        return (UrlsNamed.writtenIn(task.words) + under).distinct()
    }

    // The last paragraph under the first when it is all addresses, each alone on its line.
    private fun listedIn(said: String): List<String> = said
        .substringAfterLast("\n\n", "")
        .lines()
        .filter { it.isNotBlank() }
        .takeIf { lines -> lines.all { isListed(it) } }
        .orEmpty()
        .map { it.trim() }

    /**
     * Whether [task]'s own words write a word of [title], a note's name: "add what <address> says to my Lisbon trip
     * note" names "Lisbon trip". The words of a page's address are not the request's.
     */
    fun names(title: String, task: TurnTask): Boolean {
        val said = FrameWords.of(task.text.replace(MarkdownPatterns.WEB_ADDRESS, " "))

        return FrameWords.of(text = title).any { FrameWords.holds(said, it) }
    }

    /**
     * Whether [task] writes one page in its own words: "save <address> as a note". The pages
     * listed alone under a request are not its words: the person ticked them among the sources a search found.
     */
    fun isOnePageGiven(task: TurnTask): Boolean {
        val own = task
            .words
            .lines()
            .filterNot { isListed(it) }
            .flatMap { UrlsNamed.writtenIn(it) }

        return own.size == 1
    }

    // A line that is an address and nothing else.
    private fun isListed(line: String): Boolean = UrlsNamed.writtenIn(text = line).singleOrNull() == line.trim()
}
