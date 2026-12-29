package app.notekea.clips.data.browser

import app.notekea.core.platform.domain.OperatingSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Which of Google's zips each computer downloads. */
class ChromiumBuildTest {
    private val computers = listOf(
        OperatingSystem.LINUX to "amd64",
        OperatingSystem.LINUX to "aarch64",
        OperatingSystem.MACOS to "x86_64",
        OperatingSystem.MACOS to "aarch64",
        OperatingSystem.WINDOWS to "amd64",
        OperatingSystem.WINDOWS to "aarch64"
    )

    @Test
    fun `every system and processor has its build, from Google's own server and with a checksum`() {
        val builds = computers.map { (system, processor) -> ChromiumBuild.of(system, processor) }

        assertEquals(
            listOf("linux64", "linux-arm64", "mac-x64", "mac-arm64", "win64", "win64"),
            builds.map { it.platform }
        )

        assertTrue(
            builds.all { build ->
                val file = build.archived.archive

                file.url.startsWith("https://storage.googleapis.com/chrome-for-testing-public/") &&
                    file.url.endsWith("/${build.platform}/chrome-headless-shell-${build.platform}.zip") &&
                    file.sha256.length == 64
            }
        )
    }
}
