package app.notekea.feature.clips.data.browser

import java.nio.file.Path

internal class BrowserProfile(val path: Path, private val profiles: BrowserProfiles) {
    fun delete() = profiles.delete(path)
}
