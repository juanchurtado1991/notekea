package app.notekea.cards.domain

/** How the cards read a note's words, links, "name: value" lines and yes or no, the same wherever they are read. */
internal object CardPatterns {
    /** A word: letters and digits together, "Delicias", "40". */
    val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")

    /** A link or an embed, of the vault or of Markdown: `[[Rent]]`, `![[plan.png]]`, `[site](https://x.com)`. */
    val LINK = Regex(pattern = "!?(?:\\[\\[[^\\]]+]]|\\[[^\\]]+]\\([^)]+\\))")

    /** An address written out: "https://x.com/a". */
    val ADDRESS = Regex(pattern = "\\w+://\\S+")

    /**
     * A fact by its name in a note's text: a name of three letters or more, a colon and a space, and its value
     * ("time: 30 min"); never "https://".
     */
    val NAMED_FACT = Regex(pattern = "\\p{L}[\\p{L}\\d _-]{2,}:\\s+(\\S.*)")

    /**
     * A property's line, its name and its value: any name a property may have ("app.version: 2"), as a property is
     * named by the note's properties, not by its text.
     */
    val PROPERTY = Regex(pattern = "^([^\\s:#>|-][^:]*?)\\s*:\\s+(.+)$")

    /** Whether [value] only says yes or no: "true", "no.", "Sí". */
    fun isFlag(value: String): Boolean = value.trim().trimEnd('.').lowercase() in FLAGS

    private val FLAGS = setOf("true", "false", "yes", "no", "sí", "si")
}
