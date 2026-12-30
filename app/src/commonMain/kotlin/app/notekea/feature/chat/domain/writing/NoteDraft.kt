package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.files.RelativePath

data class NoteDraft(val path: RelativePath, val text: String)
