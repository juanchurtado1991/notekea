package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.web.domain.WebHost

/**
 * The links of an answer, kept only when they lead where the turn has been: a small model may end an answer from the
 * notes with a link it made up, "[site](https://example.com/greenhouse)".
 */
internal object AnswerLinks {
    /**
     * [answer] without its links to any page but the [pages] seen, by default those [known] (the task and what the
     * turn found) writes: a link's words stay when they write something of [known] ("Budget 2026", a note read), and
     * go with it when they do not ("site", "aquí") or are a tool's call written out ("read \"Rosa Quesada\"").
     */
    fun kept(answer: String, known: String, pages: Set<String> = ReadPage.pagesIn(known)): String {
        // "[https://…]", an address in a link's brackets alone, is made the link it stands for, so it can be opened.
        val linked = BARE.replace(answer) { bare ->
            val address = bare.groupValues[1]
            "[${WebHost.of(address)}]($address)"
        }

        val seen = FrameWords.of(known)

        return LINK
            .replace(input = linked) { link ->
                val words = link.groupValues[WORDS].trim()
                val isKnown = ReadPage.pagesIn(link.groupValues[WHERE]).all { it in pages }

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
    private const val WORDS = 2
    private const val WHERE = 3

    // A web link and the spaces before it: BEFORE, then the link's WORDS and WHERE it leads.
    private val LINK = Regex("([ \\t]*)${MarkdownPatterns.WEB_LINK.pattern}")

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
