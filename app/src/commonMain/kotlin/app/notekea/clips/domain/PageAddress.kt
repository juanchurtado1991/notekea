package app.notekea.clips.domain

import app.notekea.core.domain.markdown.WebAddress

object PageAddress {
    internal val COPY = Regex("\\.(md|txt|html?)$", RegexOption.IGNORE_CASE)

    fun keyOf(address: String, isCaseKept: Boolean = false): String {
        val key = WebAddress
            .withoutFragment(address = address)
            .substringBefore(delimiter = '?')
            .substringAfter(delimiter = "://")
            .removePrefix(prefix = "www.")
            .replace(oldValue = "/_llms/", newValue = "/")
            .trimEnd('/')
            .replace(regex = COPY, replacement = "")
            .removeSuffix("/index")

        return if (isCaseKept) key else key.lowercase()
    }
}
