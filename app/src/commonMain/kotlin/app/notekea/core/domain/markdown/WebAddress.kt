package app.notekea.core.domain.markdown

object WebAddress {
    private const val PUNCTUATION = "?!.,:;*_~'\"\\]\\[`"

    /** Possessive quantifiers avoid stack overflow on long addresses; a `(` must have its `)`. */
    val BARE = Regex(
        "(?<![\\w/])https?://(?:[$PUNCTUATION]*+(?:[^\\s<>()|$PUNCTUATION]++|\\([^\\s<>()|]*+\\)))++",
        RegexOption.IGNORE_CASE
    )

    val BRACKETED = bracketedOf("https?://")

    val BRACKETED_ANY = Regex("<([A-Za-z][A-Za-z0-9+.-]{1,31}:[^\\s<>]*|$EMAIL)>")

    private const val EMAIL_LABEL = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
    private const val EMAIL = "[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@$EMAIL_LABEL(?:\\.$EMAIL_LABEL)*+"

    private const val DEFAULT_SCHEME = "https://"
    private const val MAIL_SCHEME = "mailto:"

    /** The bound (a host has 127 parts at most) avoids stack overflow on long text. */
    const val INNER_HOST_PARTS = "(?:\\.[\\p{L}\\p{N}-]+){0,125}"
    private val HOST = "(?:localhost|[^\\s/?#:.@]+(?:\\.[^\\s/?#:.@]+)++|\\[[0-9a-fA-F:]+])"

    private fun bracketedOf(scheme: String): Regex = Regex("<($scheme[^\\s<>]+)>")

    private val VALID = listOf(
        Regex("https?://(?:[^\\s/?#@]+@)?$HOST(?::\\d{1,5})?(?:[/?#]\\S*)?", RegexOption.IGNORE_CASE),
        Regex("mailto:[^\\s@]+@[^\\s@]+", RegexOption.IGNORE_CASE),
        Regex("(?!https?:)[A-Za-z][A-Za-z0-9+.-]*://\\S+", RegexOption.IGNORE_CASE)
    )
    private val SCHEME = Regex("^(?:[a-z][a-z0-9+.-]*://|mailto:)", RegexOption.IGNORE_CASE)

    fun completed(typed: String): String? {
        val trimmed = typed.trim()
        val title = MarkdownPatterns.LINK_TITLE
            .find(trimmed)
            ?.value
            .orEmpty()
        val address = trimmed.removeSuffix(title)
        val hasScheme = SCHEME.containsMatchIn(address)
        val whole = if (hasScheme) address else DEFAULT_SCHEME + address

        return (whole + title).takeIf {
            VALID.any { it.matches(whole) }
        }
    }

    fun isEditable(address: String, text: String): Boolean {
        val hasOwnText = address != text && address != MAIL_SCHEME + text
        return hasOwnText || BARE.matches(address)
    }

    fun asLinkTarget(address: String): String = address
        .replace(" ", "%20")
        .replace("(", "%28")
        .replace(")", "%29")

    fun withoutFragment(address: String): String = address.substringBefore(FRAGMENT_MARK)

    fun isFragmentOnly(href: String): Boolean = href.startsWith(FRAGMENT_MARK)

    private const val FRAGMENT_MARK = '#'
}
