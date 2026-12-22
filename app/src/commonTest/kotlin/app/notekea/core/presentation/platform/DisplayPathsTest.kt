package app.notekea.core.presentation.platform

import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.vault.presentation.welcome.WelcomePreviewData
import kotlin.test.Test
import kotlin.test.assertEquals

class DisplayPathsTest {
    private val linux = WelcomePreviewData.platformConventions

    @Test
    fun `the home folder is written as a tilde on macOS and Linux`() {
        val macos = linux.copy(
            OperatingSystem.MACOS,
            homeDirectory = "/home/ana/"
        )

        assertEquals(
            listOf("~/Notes", "~", "/home/anabel/Notes", "/srv/Notes", "~/Work"),
            listOf(
                displayPath("/home/ana/Notes", linux),
                displayPath("/home/ana", linux),
                displayPath("/home/anabel/Notes", linux),
                displayPath("/srv/Notes", linux),
                displayPath("/home/ana/Work", macos)
            )
        )
    }

    @Test
    fun `windows paths and an unknown home stay as they are`() {
        val windows = linux.copy(
            OperatingSystem.WINDOWS,
            homeDirectory = "C:\\Users\\ana"
        )

        assertEquals(
            listOf("C:\\Users\\ana\\Notes", "/home/ana/Notes"),
            listOf(
                displayPath("C:\\Users\\ana\\Notes", windows),
                displayPath(
                    "/home/ana/Notes",
                    linux.copy(homeDirectory = "")
                )
            )
        )
    }
}
