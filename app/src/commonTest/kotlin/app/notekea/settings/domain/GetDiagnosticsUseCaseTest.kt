package app.notekea.settings.domain

import app.notekea.core.logging.domain.FakeLogStore
import app.notekea.core.platform.domain.FakeSystemEnvironment
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetDiagnosticsUseCaseTest {
    private val environment = FakeSystemEnvironment(
        "Windows 11",
        "C:\\Users\\ana",
        operatingSystemVersion = "10.0",
        javaVersion = "21.0.11",
        appVersion = "0.1.0-alpha (m1-rc1)"
    )

    @Test
    fun `the diagnostics hold the versions and the last lines of the log`() = runTest {
        val log = (1..150).map { "line $it" }

        val text = GetDiagnosticsUseCase(
            environment,
            FakeLogStore(log)
        )()

        val lines = text.lines()

        assertEquals(
            listOf(
                "Notekea diagnostics",
                "Version: 0.1.0-alpha (m1-rc1)",
                "OS: Windows 11 10.0",
                "Java: 21.0.11",
                "Recent log:",
                "line 51"
            ),
            lines.take(6)
        )

        assertEquals(
            "line 150",
            lines.dropLast(1).last()
        )

        assertEquals(
            GetDiagnosticsUseCase.LOG_LINES + 5,
            lines.size - 1
        )
    }

    @Test
    fun `an empty log says so`() = runTest {
        val text = GetDiagnosticsUseCase(
            environment,
            FakeLogStore()
        )()

        assertEquals(
            "(nothing logged yet)",
            text.trimEnd().lines().last()
        )
    }
}
