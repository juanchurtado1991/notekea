package app.notekea.clips.presentation

/** The clip [dialog] and the [update] of the web sources, which may run at the same time. */
data class ClipState(
    val dialog: ClipDialogState = ClipDialogState(),
    val update: ClipUpdateState = ClipUpdateState()
)
