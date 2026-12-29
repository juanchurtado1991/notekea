package app.notekea.clips.data.browser

import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.platform.domain.OperatingSystem
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** The browser of the system pages are read with, looked for where its own installer puts it. */
class InstalledBrowsersTest {
    private val environment = FakeSystemEnvironment(
        "any",
        "/Users/zoë",
        environmentVariables = mapOf("ProgramFiles" to "C:/Program Files", "LocalAppData" to "C:/Users/zoë/AppData")
    )

    private fun first(system: OperatingSystem, vararg there: String): String? {
        val programs = there.map { Path.of(it) }

        return InstalledBrowsers(system, environment) { it in programs }
            .first()
            ?.let { "${it.name}: ${it.program.toString().replace('\\', '/')}" }
    }

    @Test
    fun `each system's browser is found in its place, also one installed for a single person`() {
        assertEquals(
            listOf(
                "Google Chrome: /opt/google/chrome/chrome",
                "Google Chrome: /Users/zoë/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
                "Google Chrome: C:/Users/zoë/AppData/Google/Chrome/Application/chrome.exe"
            ),
            listOf(
                first(OperatingSystem.LINUX, "/opt/google/chrome/chrome"),
                first(
                    OperatingSystem.MACOS,
                    "/Users/zoë/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
                ),
                first(OperatingSystem.WINDOWS, "C:/Users/zoë/AppData/Google/Chrome/Application/chrome.exe")
            )
        )
    }

    @Test
    fun `Chrome goes before Edge, and Edge alone is used`() {
        val chrome = "/opt/google/chrome/chrome"
        val edge = "/opt/microsoft/msedge/msedge"

        assertEquals(
            listOf("Google Chrome: $chrome", "Microsoft Edge: $edge"),
            listOf(first(OperatingSystem.LINUX, edge, chrome), first(OperatingSystem.LINUX, edge))
        )
    }

    @Test
    fun `one from a Snap is not used, nor a computer with none given one`() {
        assertEquals(
            listOf(null, null, null),
            listOf(
                first(OperatingSystem.LINUX, "/snap/bin/chromium"),
                first(OperatingSystem.MACOS),
                first(OperatingSystem.WINDOWS)
            )
        )
    }
}
