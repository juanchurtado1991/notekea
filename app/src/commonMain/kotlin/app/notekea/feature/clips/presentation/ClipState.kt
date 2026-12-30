package app.notekea.feature.clips.presentation

data class ClipState(val dialog: ClipDialogState = ClipDialogState(), val update: ClipUpdateState = ClipUpdateState())
