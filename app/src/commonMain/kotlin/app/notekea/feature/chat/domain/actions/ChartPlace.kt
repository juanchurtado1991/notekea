package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath

data class ChartPlace(val path: RelativePath, val before: String? = null)
