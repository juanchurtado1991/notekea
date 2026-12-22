package app.notekea.chat.domain.sources

import app.notekea.core.web.domain.WebResult

/** A page a web search found, with its site's [trust], for the person to approve when it is new. */
data class FoundSource(
    val result: WebResult,
    val trust: SourceTrust.Trust
)
