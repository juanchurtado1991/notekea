package app.notekea.clips.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface ClipEffect {
    /** The clip was written at [path]: the window opens it. */
    data class Opened(val path: RelativePath) : ClipEffect

    /** An update rewrote the note at [path]: an editor that has it open reads it again. */
    data class Rewritten(val path: RelativePath) : ClipEffect
}
