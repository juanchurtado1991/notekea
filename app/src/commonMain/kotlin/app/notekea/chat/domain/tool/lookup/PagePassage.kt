package app.notekea.chat.domain.tool.lookup

/** A part of a page a turn read, in the page's own words ([text]), with the page's [address]. */
data class PagePassage(
    val address: String,
    val text: String
)
