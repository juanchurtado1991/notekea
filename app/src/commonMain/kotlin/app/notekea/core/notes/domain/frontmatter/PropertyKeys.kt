package app.notekea.core.notes.domain.frontmatter

object PropertyKeys {
    private val VALID = Regex("[\\p{L}\\p{N}_][\\p{L}\\p{N} _.-]*")

    val LINE = Regex("^([^\\s:#>|-][^:]*?)\\s*:\\s+(.+)$")

    private val OTHER_NAMES = mapOf("tag" to "tags", "alias" to "aliases")

    fun nameOf(key: String): String = key.lowercase().let { OTHER_NAMES[it] ?: it }

    fun isSame(one: String, other: String): Boolean = nameOf(one) == nameOf(other)

    fun isValid(key: String, existing: Collection<String>, renaming: String? = null): Boolean =
        VALID.matches(key) &&
            key == key.trim() &&
            existing.none { it != renaming && isSame(it, key) }

    fun isTags(key: String): Boolean = isSame(key, KnownProperty.TAGS.key)
}
