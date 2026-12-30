package app.notekea.chat.domain.sources

import app.notekea.core.notes.domain.RelativePath

data class ClippedPage(val path: RelativePath, val text: String)
