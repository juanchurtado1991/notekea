package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.WebAddress
import app.notekea.core.notes.domain.links.percentDecoded
import app.notekea.core.web.domain.WebHost
import app.notekea.feature.chat.domain.actions.UrlsNamed

data class ReadPage(val address: String, val text: String) {
    val title: String get() = text.substringBefore('\n')

    val host: String get() = WebHost.of(address)

    fun named(): ReadPage = copy(text = "")

    companion object {
        fun isAddress(source: String): Boolean = UrlsNamed.writtenIn(source).isNotEmpty()

        fun keyOf(address: String): String {
            val named = percentDecoded(target = WebAddress.withoutFragment(address)).substringAfter("://").trimEnd('/')
            val site = named.takeWhile { it != '/' && it != '?' }
            return site.lowercase().removePrefix("www.") + named.drop(site.length)
        }
    }
}
