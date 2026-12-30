package app.notekea.feature.clips.data.browser

import app.notekea.core.platform.domain.OperatingSystem
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds

class StandInWebTest {
    @Test
    fun `a program that never ended fails the test that left it`() {
        val web = StandInWeb(emptyMap(), 200.milliseconds)
        val waits = if (RealBrowser.system == OperatingSystem.WINDOWS) "ping -n 60 127.0.0.1" else "sleep 60"
        val left = ProcessBuilder(waits.split(" ")).start()

        try {
            assertFailsWith<IllegalStateException> { web.close() }
        } finally {
            left.destroyForcibly()
        }
    }
}
