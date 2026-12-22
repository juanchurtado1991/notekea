package app.notekea.cards.domain

import app.notekea.core.domain.markdown.MarkdownPatterns

/** How the cards read a note's words, links, "name: value" lines and yes or no, the same wherever they are read. */
internal object CardPatterns {
    /** A word: letters and digits together, "Delicias", "40". */
    val WORD = Regex("[\\p{L}\\p{N}]+")

    /** An address written out: "https://x.com/a". */
    private val ADDRESS = Regex("\\w+://\\S+")

    /**
     * A fact by its name in a note's text: a name of three letters or more, a colon and a space, and its value
     * ("time: 30 min"); never "https://".
     */
    val NAMED_FACT = Regex("\\p{L}[\\p{L}\\d _-]{2,}:\\s+(\\S.*)")

    /** What [value] says once its links and the addresses written out are left out. */
    fun saidOf(value: String): String = ADDRESS.replace(MarkdownPatterns.LINK.replace(value, ""), "")

    /** Whether [value] only says yes or no: "true", "no.", "Sí". */
    fun isFlag(value: String): Boolean = value.trim().trimEnd('.').lowercase() in FLAGS

    private val FLAGS = setOf("true", "false", "yes", "no", "sí", "si")
}
