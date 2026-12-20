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
    val ADDRESS = Regex(pattern = "https?://[^\\s)\\]>\"']+")

    /**
     * [answer] without the links to a site [known] (the task and what the turn found) never names: its words stay
     * when they write something the turn has seen ("Budget 2026", a note read), and go with it when they do not
     * ("site", "aquí") or are a tool's call written out ("read \"Rosa Quesada\"").
     */
    fun kept(answer: String, known: String): String {
        val sites = ADDRESS
            .findAll(input = known)
            .map { WebHost.of(address = it.value) }
            .toSet()

        // "[https://…]", an address in a link's brackets alone, is made the link it stands for, so it can be opened.
        val linked = BARE.replace(input = answer) { bare ->
            val address = bare.groupValues[1]
            "[${WebHost.of(address = address)}]($address)"
        }

        val seen = FrameWords.of(text = known)

        return LINK
            .replace(input = linked) { link ->
                val words = link.groupValues[WORDS].trim()
                val isKnown = WebHost.of(address = link.groupValues[WHERE]) in sites

                val isUnseen = FrameWords.of(text = words).none {
                    it in seen
                }

                val isEmpty = TRACE.containsMatchIn(input = words) || isUnseen

                when {
                    isKnown -> link.value
                    isEmpty -> ""
                    else -> link.groupValues[BEFORE] + words
                }
            }
            .replace(regex = LEFT_OPEN, replacement = "")
            .replace(regex = BEFORE_STOP, replacement = "$1")
            .trim()
    }

    private const val BEFORE = 1
    private const val WORDS = 2
    private const val WHERE = 3

    // A web link and the spaces before it: BEFORE, then the link's WORDS and WHERE it leads.
    private val LINK = Regex(pattern = "([ \\t]*)${MarkdownPatterns.WEB_LINK.pattern}")

    private val BARE = Regex(pattern = "\\[(https?://[^\\]\\s]+)](?!\\()")

    // "()" and "[]" a link left behind, and the space before a full stop.
    private val LEFT_OPEN = Regex(pattern = "[ \\t]*(\\(\\s*\\)|\\[\\s*])")
    private val BEFORE_STOP = Regex(pattern = "[ \\t]+([.,;:])")

    // A tool's call as the loop writes its result's heading: the tool, then in quotes what it was called with.
    private val TRACE = Regex(pattern = "^\\p{Ll}[\\p{Ll}_]* \"")
}
