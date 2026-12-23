package app.notekea.core.notes.domain.frontmatter

/** Which names a property can have: YAML keys the form writes without quotes. */
object PropertyKeys {
    private val VALID = Regex("[\\p{L}\\p{N}_][\\p{L}\\p{N} _.-]*")

    /**
     * A property's line, name in group 1 and value in group 2: any name ("app.version: 2"), never a comment, block or
     * list item ("# x", "> x", "| x", "- x").
     */
    val LINE = Regex("^([^\\s:#>|-][^:]*?)\\s*:\\s+(.+)$")

    // The names Obsidian reads a note's tags and aliases under besides their own.
    private val OTHER_NAMES = mapOf("tag" to "tags", "alias" to "aliases")

    /** What a note's property is read by: one key whatever its case, `tag` being `tags` and `alias` being `aliases`. */
    fun nameOf(key: String): String = key.lowercase().let { OTHER_NAMES[it] ?: it }

    /** Whether a note reads [one] and [other] as one property, so only the first it writes counts. */
    fun isSame(one: String, other: String): Boolean = nameOf(one) == nameOf(other)

    /** Whether [key] can name a new property next to [existing] ones; a rename may keep its own name. */
    fun isValid(key: String, existing: Collection<String>, renaming: String? = null): Boolean =
        VALID.matches(key) &&
            key == key.trim() &&
            existing.none { it != renaming && isSame(it, key) }

    /** The tags property, shown as `#` tags like those in the text. */
    fun isTags(key: String): Boolean = isSame(key, KnownProperty.TAGS.key)
}
