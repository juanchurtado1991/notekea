package app.notekea.clips.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface ClipEffect {
    data class Opened(val path: RelativePath) : ClipEffect

    data class Rewritten(val path: RelativePath) : ClipEffect
}
