package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath

data class DonePlan(
    val id: Long,
    val created: List<RelativePath> = emptyList(),
    val changed: List<RelativePath> = emptyList(),
    val moved: List<Pair<RelativePath, RelativePath>> = emptyList(),
    val trashed: List<RelativePath> = emptyList(),
    val opened: RelativePath? = null,
    val canUndo: Boolean = true
)
