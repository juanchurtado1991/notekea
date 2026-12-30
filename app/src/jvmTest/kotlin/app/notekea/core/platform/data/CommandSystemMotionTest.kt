package app.notekea.core.platform.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.platform.domain.OperatingSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class CommandSystemMotionTest {
    @Test
    fun `each system's answer says reduced or not, and no answer says not`() = runTest {
        val dispatchers = FakeAppDispatchers(StandardTestDispatcher(testScheduler))

        val answers = listOf(
            Triple(OperatingSystem.LINUX, "(<false>,)\n", true),
            Triple(OperatingSystem.LINUX, "(<<false>>,)\n", true),
            Triple(OperatingSystem.LINUX, "(<true>,)\n", false),
            Triple(
                OperatingSystem.LINUX,
                "Error: GDBus.Error:org.freedesktop.portal.Error.NotFound",
                false
            ),
            Triple(OperatingSystem.LINUX, null, false),
            Triple(OperatingSystem.MACOS, "1\n", true),
            Triple(OperatingSystem.MACOS, "0\n", false),
            Triple(OperatingSystem.MACOS, "The domain/default pair does not exist\n", false),
            Triple(OperatingSystem.WINDOWS, "    MinAnimate    REG_SZ    0\r\n\r\n", true),
            Triple(OperatingSystem.WINDOWS, "    MinAnimate    REG_SZ    1\r\n\r\n", false)
        )

        assertEquals(
            answers.map { it.third },
            answers.map { (system, output, _) ->
                CommandSystemMotion(
                    system,
                    dispatchers,
                    { output }
                ).isReduced()
            }
        )
    }
}
