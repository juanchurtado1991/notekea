package app.notekea.core.domain.markdown

/** Addresses of the web in a note: the ones written alone, which are links too, and the ones typed for a new link. */
object WebAddress {
    /** An address alone in a text, without the punctuation after it; a `(` in it has its `)`. */
    val BARE = Regex(
        pattern = "(?<![\\w/])https?://(?:[^\\s<>()|]|\\([^\\s<>()|]*\\))*" +
            "(?:[^\\s<>()|?!.,:;*_~'\"\\]\\[`]|\\([^\\s<>()|]*\\))",
        option = RegexOption.IGNORE_CASE
    )

    /** A web address written between `<` and `>`, an autolink: group 1 holds the address. */
    val BRACKETED = bracketedOf(scheme = "https?://")

    /**
     * An autolink as CommonMark reads one, for a reader that leaves every one alone: a scheme of 2 to 32 characters
     * and `:` (`<mailto:a@b.c>`, `<obsidian://open>`), or an e-mail address (`<a@b.c>`); `<b>` and `<#x<y>` are none.
     */
    val BRACKETED_ANY = Regex(pattern = "<([A-Za-z][A-Za-z0-9+.-]{1,31}:[^\\s<>]*|$EMAIL)>")

    // CommonMark's e-mail autolink, the address between `<` and `>`.
    private const val EMAIL_LABEL = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
    private const val EMAIL = "[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@$EMAIL_LABEL(?:\\.$EMAIL_LABEL)*"

    private const val DEFAULT_SCHEME = "https://"
    private const val MAIL_SCHEME = "mailto:"
    private val HOST = "(?:localhost|[^\\s/?#:.@]+(?:\\.[^\\s/?#:.@]+)+|\\[[0-9a-fA-F:]+])"

    private fun bracketedOf(scheme: String): Regex = Regex(pattern = "<($scheme[^\\s<>]+)>")

    private val VALID = listOf(
        Regex(
            pattern = "https?://(?:[^\\s/?#@]+@)?$HOST(?::\\d{1,5})?(?:[/?#]\\S*)?",
            option = RegexOption.IGNORE_CASE
        ),
        Regex(pattern = "mailto:[^\\s@]+@[^\\s@]+", option = RegexOption.IGNORE_CASE),
        Regex(
            pattern = "(?!https?:)[A-Za-z][A-Za-z0-9+.-]*://\\S+",
            option = RegexOption.IGNORE_CASE
        )
    )
    private val SCHEME = Regex(
        pattern = "^(?:[a-z][a-z0-9+.-]*://|mailto:)",
        option = RegexOption.IGNORE_CASE
    )

    /** A link's own title, as in `[text](address "title")`. */
    private val TITLE = Regex(pattern = "\\s+(?:\"[^\"]*\"|'[^']*')$")

    /** [typed] as a link's address, with `https://` when it names no scheme; null when it leads nowhere. */
    fun completed(typed: String): String? {
        val trimmed = typed.trim()
        val title = TITLE.find(input = trimmed)?.value.orEmpty()
        val address = trimmed.removeSuffix(suffix = title)
        val hasScheme = SCHEME.containsMatchIn(input = address)
        val whole = if (hasScheme) address else DEFAULT_SCHEME + address

        return (whole + title).takeIf {
            VALID.any { it.matches(input = whole) }
        }
    }

    /**
     * Whether the link to [address] that shows [text] is one its button edits: it has a text of its own, or it is an
     * address of the web alone. The others (`a@b.com`) are edited as text.
     */
    fun isEditable(address: String, text: String): Boolean {
        val hasOwnText = address != text && address != MAIL_SCHEME + text
        return hasOwnText || BARE.matches(input = address)
    }

    /** [address] without the place in its page, its `#` and what follows it: `a.com/p#History` is `a.com/p`. */
    fun withoutFragment(address: String): String =
        address.substringBefore(delimiter = FRAGMENT_MARK)

    /** Whether a link's [href] is only a place in its own page (`#top`), leading to no other. */
    fun isFragmentOnly(href: String): Boolean = href.startsWith(char = FRAGMENT_MARK)

    private const val FRAGMENT_MARK = '#'
}
