package app.notekea.feature.clips.domain.article

import app.notekea.core.common.markdown.WebAddress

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
