package app.notekea.chat.domain.sources

import app.notekea.core.web.domain.WebResult

data class FoundSource(val result: WebResult, val trust: SourceTrust.Trust)
