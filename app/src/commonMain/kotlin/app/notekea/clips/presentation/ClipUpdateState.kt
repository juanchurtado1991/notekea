package app.notekea.clips.presentation

import app.notekea.clips.domain.UpdateStep

data class ClipUpdateState(
    val step: UpdateStep? = null,
    val isShown: Boolean = false,
    val daysSinceLast: Int? = null,
    val hasFailed: Boolean = false
)
