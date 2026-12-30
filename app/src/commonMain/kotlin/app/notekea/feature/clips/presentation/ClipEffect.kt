package app.notekea.feature.clips.presentation

import app.notekea.core.common.files.RelativePath

sealed interface ClipEffect {
    data class Opened(val path: RelativePath) : ClipEffect

    data class Rewritten(val path: RelativePath) : ClipEffect
}
