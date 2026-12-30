package app.notekea.feature.meetings.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingVoice
import java.io.IOException
import java.nio.file.AccessDeniedException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DeviceSoundTest {
    private val timeSource = TestTimeSource()

    @Test
    fun `goes to the device the system changes to, and closes all when there is none`() = runTest {
        val system = FakeSoundSystem("speakers")
        val heard = mutableListOf<String>()

        val end = sound { system }.listen(MeetingVoice.OTHERS) {
            heard += it.decodeToString()
            timeSource += 600.milliseconds
            if (heard.size == 1) system.device = "headphones"
            if (heard.size == 4) system.device = null
        }

        assertEquals(MeetingError.NoDevice(MeetingVoice.OTHERS), end)
        assertEquals(listOf("speakers", "speakers", "headphones", "headphones"), heard)

        assertEquals(
            listOf("open speakers", "close speakers", "open headphones", "close headphones", "close"),
            system.calls
        )
    }

    @Test
    fun `a device that goes away is not heard forever`() = runTest {
        val system = FakeSoundSystem("microphone")
        var heard = 0

        sound { system }.listen(MeetingVoice.YOU) {
            heard++
            system.isDeviceGone = true
            system.device = null
        }

        assertEquals(1, heard)
    }

    @Test
    fun `says why it cannot listen`() = runTest {
        val you = MeetingVoice.YOU

        assertEquals(
            listOf(
                MeetingError.NotAllowed(you),
                MeetingError.NotOpen(you),
                MeetingError.NoDevice(you),
                MeetingError.NotSupported(you),
                MeetingError.NotSupported(you)
            ),
            listOf(
                sound { FakeSoundSystem("microphone", AccessDeniedException("microphone")) },
                sound { FakeSoundSystem("microphone", IOException()) },
                sound { throw IOException() },
                sound { throw UnsatisfiedLinkError() },
                sound { throw NoClassDefFoundError() }
            ).map { it.listen(you) {} }
        )
    }

    private fun TestScope.sound(connect: () -> SoundSystem) =
        DeviceSound(connect, FakeAppDispatchers(StandardTestDispatcher(testScheduler)), timeSource)
}
