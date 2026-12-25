package app.notekea.core.domain.markdown

/** Web addresses in a note: those written alone, which are links too, and those typed for a new link. */
object WebAddress {
    // What an address may hold but not end with.
    private const val PUNCTUATION = "?!.,:;*_~'\"\\]\\[`"

    /**
     * An address alone, without the punctuation after it; a `(` in it has its `)`. Possessive, or a long one would
     * overflow the stack.
     */
    val BARE = Regex(
        "(?<![\\w/])https?://(?:[$PUNCTUATION]*+(?:[^\\s<>()|$PUNCTUATION]++|\\([^\\s<>()|]*+\\)))++",
        RegexOption.IGNORE_CASE
    )

    // What a sentence, or bold and code around an address, may put after it.
    private const val STOPS = "?!.,:;*_~'…"

    // An address in any text, a link's too: it also ends at a quote or a square bracket, so a link whose words are its
    // address holds two.
    private val WRITTEN = Regex(
        "https?://(?:[$STOPS]*+(?:[^\\s<>()\\[\\]`|\"$STOPS]++|\\([^\\s<>()]*+\\)))++",
        RegexOption.IGNORE_CASE
    )

    /** The addresses [text] writes, alone, in a link, in code or in bold, each without what stands around it. */
    fun writtenIn(text: String): List<String> = WRITTEN.findAll(text).map { it.value }.toList()

    /** A web autolink between `<` and `>`: group 1 holds the address. */
    val BRACKETED = bracketedOf("https?://")

    /**
     * Any autolink as CommonMark reads it: a 2–32 character scheme and `:`, or an e-mail address; `<b>` and `<#x<y>`
     * are none.
     */
    val BRACKETED_ANY = Regex("<([A-Za-z][A-Za-z0-9+.-]{1,31}:[^\\s<>]*|$EMAIL)>")

    // CommonMark's e-mail autolink, the address between `<` and `>`.
    private const val EMAIL_LABEL = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
    private const val EMAIL = "[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@$EMAIL_LABEL(?:\\.$EMAIL_LABEL)*+"

    private const val DEFAULT_SCHEME = "https://"
    private const val MAIL_SCHEME = "mailto:"

    /** The parts of a host between its first and its last; it has 127 at most, and with no bound a long text overflows. */
    const val INNER_HOST_PARTS = "(?:\\.[\\p{L}\\p{N}-]+){0,125}"
    private val HOST = "(?:localhost|[^\\s/?#:.@]+(?:\\.[^\\s/?#:.@]+)++|\\[[0-9a-fA-F:]+])"

    private fun bracketedOf(scheme: String): Regex = Regex("<($scheme[^\\s<>]+)>")

    private val VALID = listOf(
        Regex(
            "https?://(?:[^\\s/?#@]+@)?$HOST(?::\\d{1,5})?(?:[/?#]\\S*)?",
            RegexOption.IGNORE_CASE
        ),
        Regex("mailto:[^\\s@]+@[^\\s@]+", RegexOption.IGNORE_CASE),
        Regex(
            "(?!https?:)[A-Za-z][A-Za-z0-9+.-]*://\\S+",
            RegexOption.IGNORE_CASE
        )
    )
    private val SCHEME = Regex(
        "^(?:[a-z][a-z0-9+.-]*://|mailto:)",
        RegexOption.IGNORE_CASE
    )

    /** [typed] with `https://` when it names no scheme; null when it leads nowhere. */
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

    /**
     * Whether its button edits the link: it has its own text, or is a web address alone. Others (`a@b.com`) are edited
     * as text.
     */
    fun isEditable(address: String, text: String): Boolean {
        val hasOwnText = address != text && address != MAIL_SCHEME + text
        return hasOwnText || BARE.matches(address)
    }

    /** [address] with what would end a Markdown link's target early encoded: spaces and parentheses. */
    fun asLinkTarget(address: String): String = address
        .replace(" ", "%20")
        .replace("(", "%28")
        .replace(")", "%29")

    /** `a.com/p#History` is `a.com/p`. */
    fun withoutFragment(address: String): String = address.substringBefore(FRAGMENT_MARK)

    /** Whether [href] is only a place in its own page (`#top`). */
    fun isFragmentOnly(href: String): Boolean = href.startsWith(FRAGMENT_MARK)

    private const val FRAGMENT_MARK = '#'
}
