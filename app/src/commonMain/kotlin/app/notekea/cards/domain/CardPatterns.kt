package app.notekea.cards.domain

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.frontmatter.YamlValues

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

    /**
     * Whether [value] is a property's yes or no as YAML writes it: "true", "no.". One written in the note's language
     * ("sí", "ja") is told by the model that sorts its card ([CardKind.YES_OR_NO]).
     */
    fun isFlag(value: String): Boolean = YamlValues.isBoolean(value.trim().trimEnd('.'))
}
