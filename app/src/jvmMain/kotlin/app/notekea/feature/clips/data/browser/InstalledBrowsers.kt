package app.notekea.feature.clips.data.browser

import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.SystemEnvironment
import java.nio.file.Files
import java.nio.file.Path

/** Snap and Flatpak browsers are skipped: they may not use the profile Notekea makes per run. */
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
