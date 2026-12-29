package app.notekea.clips.data.browser

import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.SystemEnvironment
import java.nio.file.Files
import java.nio.file.Path

/**
 * Chrome, Edge or Chromium where their own installers put them on [system], in that order. One from a Snap or a Flatpak
 * is not looked for: it may not use the profile Notekea makes for each run.
 */
internal class InstalledBrowsers(
    private val system: OperatingSystem,
    private val environment: SystemEnvironment,
    private val isProgram: (Path) -> Boolean = { Files.isExecutable(it) }
) {
    fun first(): BrowserProgram? = when (system) {
        OperatingSystem.LINUX -> LINUX.map { (name, path) -> name to Path.of(path) }
        OperatingSystem.MACOS -> placesUnder(MAC, listOf(MAC_APPS, environment.userHome + MAC_APPS))
        OperatingSystem.WINDOWS -> placesUnder(WINDOWS, WINDOWS_ROOTS.mapNotNull(environment::environmentVariable))
    }.firstOrNull { (_, program) -> isProgram(program) }
        ?.let { (name, program) -> BrowserProgram(name, program) }

    private fun placesUnder(browsers: List<Pair<String, String>>, roots: List<String>): List<Pair<String, Path>> =
        browsers.flatMap { (name, path) -> roots.map { name to Path.of(it, path) } }

    private companion object {
        const val CHROME = "Google Chrome"
        const val EDGE = "Microsoft Edge"
        const val CHROMIUM = "Chromium"

        // The programs themselves where a package has them, not the scripts in /usr/bin that start them.
        val LINUX = listOf(
            CHROME to "/opt/google/chrome/chrome",
            EDGE to "/opt/microsoft/msedge/msedge",
            CHROMIUM to "/usr/lib/chromium/chromium",
            CHROMIUM to "/usr/lib64/chromium-browser/chromium-browser",
            CHROMIUM to "/usr/lib64/chromium/chromium"
        )

        const val MAC_APPS = "/Applications"
        val MAC = listOf(CHROME, EDGE, CHROMIUM).map { it to "$it.app/Contents/MacOS/$it" }

        val WINDOWS_ROOTS = listOf("ProgramFiles", "ProgramFiles(x86)", "LocalAppData")
        val WINDOWS = listOf(
            CHROME to "Google/Chrome/Application/chrome.exe",
            EDGE to "Microsoft/Edge/Application/msedge.exe",
            CHROMIUM to "Chromium/Application/chrome.exe"
        )
    }
}
