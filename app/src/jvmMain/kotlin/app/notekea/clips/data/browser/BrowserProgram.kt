package app.notekea.clips.data.browser

import java.nio.file.Path

/** A browser that can read pages: its [name] as its maker writes it and its [program]. */
internal data class BrowserProgram(
    val name: String,
    val program: Path,
    // Chrome's shell with no window at all, the one Notekea downloads; a whole browser is told to show none.
    val isShell: Boolean = false
)
