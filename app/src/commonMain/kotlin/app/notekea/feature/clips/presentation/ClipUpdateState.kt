package app.notekea.feature.clips.presentation

import app.notekea.feature.clips.domain.update.UpdateStep

data class ClipUpdateState(
    val step: UpdateStep? = null,
    val isShown: Boolean = false,
    val daysSinceLast: Int? = null,
    val hasFailed: Boolean = false
)
