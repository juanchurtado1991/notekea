package app.notekea.core.notes.domain.frontmatter

/** Which names a property can have: YAML keys the form writes without quotes. */
object PropertyKeys {
    private const val TAGS = "tags"
    private val VALID = Regex(pattern = "[\\p{L}\\p{N}_][\\p{L}\\p{N} _.-]*")

    /**
     * A property's line, its name in group 1 and its value in group 2: any name a property may have
     * ("app.version: 2"), never a YAML comment, block or list item ("# x", "> x", "| x", "- x").
     */
    val LINE = Regex(pattern = "^([^\\s:#>|-][^:]*?)\\s*:\\s+(.+)$")

    /** Whether [key] can name a new property next to [existing] ones (a rename may keep its own name). */
    fun isValid(key: String, existing: Collection<String>, renaming: String? = null): Boolean =
        VALID.matches(input = key) &&
            key == key.trim() &&
            (key == renaming || key !in existing)

    /** Whether [key] is the note's tags, which are shown as `#` tags like the tags written in its text. */
    fun isTags(key: String): Boolean = key.lowercase() == TAGS
}
