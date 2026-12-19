package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.RelativePath

/** Where a chart the chat draws goes ([path]), and the file there as it is ([before]) when it draws that one again. */
data class ChartPlace(
    val path: RelativePath,
    val before: String? = null
)
