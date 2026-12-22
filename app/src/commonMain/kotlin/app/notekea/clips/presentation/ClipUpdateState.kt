package app.notekea.clips.presentation

import app.notekea.clips.domain.UpdateStep

/** The update of the web sources: how far it is, then what it changed; its dialog [isShown] when asked for. */
data class ClipUpdateState(
    val step: UpdateStep? = null,
    val isShown: Boolean = false,
    // How many days ago the web sources were last updated (0 is today), null when never: Settings → General says it.
    val daysSinceLast: Int? = null,
    // The last update read none of its pages (no connection): said where it was asked for without its dialog.
    val hasFailed: Boolean = false
)
