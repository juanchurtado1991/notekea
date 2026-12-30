package app.notekea.feature.chat.domain.sources

import app.notekea.core.common.files.RelativePath

data class ClippedPage(val path: RelativePath, val text: String)
