package app.notekea.feature.clips.data.browser

import java.nio.file.Path

internal data class BrowserProgram(
    val name: String,
    val program: Path,
    val isShell: Boolean = false
)
