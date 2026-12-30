package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.RelativePath

data class ChartPlace(val path: RelativePath, val before: String? = null)
