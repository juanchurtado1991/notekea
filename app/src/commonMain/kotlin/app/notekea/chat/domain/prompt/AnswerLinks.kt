package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.frame.FrameWords
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.web.domain.WebHost

/**
 * The links of an answer, kept only when they lead where the turn has been: a small model may end an answer from the
 * notes with a link it made up, "[site](https://example.com/greenhouse)".
 */
internal object AnswerLinks {
    /** A web address, as a task, a search or a page read writes it. */
    val ADDRESS = Regex("https?://[^\\s)\\]>\"']+")

    /**
     * [answer] without the links to a site [known] (the task and what the turn found) never names: its words stay
     * when they write something the turn has seen ("Budget 2026", a note read), and go with it when they do not
     * ("site", "aquí") or are a tool's call written out ("read \"Rosa Quesada\"").
     */
    fun kept(answer: String, known: String): String {
        if (WEB !in answer) return answer.trim()

        val sites = ADDRESS
            .findAll(input = known)
            .map { WebHost.of(it.value) }
            .toSet()

        // "[https://…]", an address in a link's brackets alone, is made the link it stands for, so it can be opened.
        val linked = BARE.replace(answer) { bare ->
            val address = bare.groupValues[1]
            "[${WebHost.of(address)}]($address)"
        }

        val seen = FrameWords.of(known)

        return LINK
            .replace(input = linked) { link ->
                val address = MarkdownPatterns.destinationOf(link.groupValues[WHERE])
                if (!address.startsWith(HTTP) || ' ' in link.groupValues[WHERE]) return@replace link.value

                val words = link.groupValues[WORDS].trim()
                val isKnown = WebHost.of(address) in sites

                val isUnseen = FrameWords.of(text = words).none {
                    it in seen
                }

                val isEmpty = TRACE.containsMatchIn(words) || isUnseen

                when {
                    isKnown -> link.value
                    isEmpty -> DROPPED
                    else -> link.groupValues[BEFORE] + words
                }
            }.replace(regex = LEFT_OPEN, replacement = DROPPED)
            .replace(regex = BEFORE_STOP, replacement = "$1")
            .replace(DROPPED, "")
            .trim()
    }

    private const val BEFORE = 1
    private const val WORDS = 3
    private const val WHERE = 4
    private const val HTTP = "http"
    private const val WEB = "://"

    // A link and the spaces before it: BEFORE, then the link's WORDS and WHERE it leads, spaces and all: a note's path
    // written as an address has them ("https://Recipes/Pasta e fagioli").
    private val LINK = Regex("([ \\t]*)${MarkdownPatterns.MARKDOWN_LINK.pattern}")

    private val BARE = Regex("\\[(https?://[^\\]\\s]+)](?!\\()")

    // Where a link was dropped, so that only what it left behind goes (review 2026-12-11: every "[ ]" and "()" of
    // the answer went, a task's box and a call's brackets too).
    private const val DROPPED = "\uE000"

    // "()" and "[]" a dropped link left behind, and the space between it and a full stop.
    private val LEFT_OPEN = Regex("[ \\t]*(\\(\\s*$DROPPED\\s*\\)|\\[\\s*$DROPPED\\s*])")
    private val BEFORE_STOP = Regex("[ \\t]*$DROPPED[ \\t]*([.,;:])")

    // A tool's call as the loop writes its result's heading: the tool, then in quotes what it was called with.
    private val TRACE = Regex("^\\p{Ll}[\\p{Ll}_]* \"")
}
