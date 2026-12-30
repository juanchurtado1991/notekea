package app.notekea.feature.meetings.data

import app.notekea.core.platform.data.JvmSystemEnvironment
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import app.notekea.feature.meetings.di.soundSystemOf
import app.notekea.feature.meetings.domain.MeetingVoice
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Assume.assumeNoException

/** Asks the computer the tests run on for the names of its devices, and listens to none. */
class SoundSystemHereTest {
    @Test
    fun `the system answers with the devices it has, or with none`() {
        val operatingSystem = ResolvePlatformConventionsUseCase(JvmSystemEnvironment())().operatingSystem

        try {
            soundSystemOf(operatingSystem)().use { system ->
                assertTrue(MeetingVoice.entries.map(system::deviceOf).none { it?.isBlank() == true })
            }
        } catch (exception: IOException) {
            // A Linux without a sound server, as those of the tests are.
            assumeNoException(exception)
        } catch (error: UnsatisfiedLinkError) {
            // Or without its library. Windows and macOS always have theirs.
            assertEquals(OperatingSystem.LINUX, operatingSystem, error.message)
            assumeNoException(error)
        }
    }
}
