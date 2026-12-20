package app.notekea.clips.domain

import app.notekea.core.domain.markdown.WebAddress

/** A page's address as one name, however it is written: the rule the clips' sections and their updates share. */
object PageAddress {
    // A copy of a page for machines: the same page, by another name.
    internal val COPY = Regex(pattern = "\\.(md|txt|html?)$", option = RegexOption.IGNORE_CASE)

    /**
     * [address] (a whole address or a path of one) without its query, fragment, scheme, "www.", "/_llms/", last
     * slash, ".md" or ".html" copy and "/index"; lower case unless [isCaseKept], for a key compared with a path as
     * the site writes it.
     */
    fun keyOf(address: String, isCaseKept: Boolean = false): String {
        val key = WebAddress
            .withoutFragment(address = address)
            .substringBefore(delimiter = '?')
            .substringAfter(delimiter = "://")
            .removePrefix(prefix = "www.")
            .replace(oldValue = "/_llms/", newValue = "/")
            .trimEnd('/')
            .replace(regex = COPY, replacement = "")
            .removeSuffix(suffix = "/index")

        return if (isCaseKept) key else key.lowercase()
    }
}
