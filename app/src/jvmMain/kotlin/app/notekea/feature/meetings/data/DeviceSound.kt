package app.notekea.feature.meetings.data

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingSound
import app.notekea.feature.meetings.domain.MeetingVoice
import co.touchlab.kermit.Logger
import java.io.IOException
import java.nio.file.AccessDeniedException
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Hears each voice from the device the system uses for it, and goes to the next one when the system does. */
internal class DeviceSound(
    private val connect: () -> SoundSystem,
    private val dispatchers: AppDispatchers,
    private val timeSource: TimeSource
) : MeetingSound {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun listen(voice: MeetingVoice, onSamples: suspend (ByteArray) -> Unit): MeetingError =
        withContext(dispatchers.io) {
            var device: String? = null

            try {
                connect().use { system ->
                    device = system.deviceOf(voice)
                    while (true) device = hear(system, voice, device ?: break, onSamples)
                    MeetingError.NoDevice(voice)
                }
            } catch (exception: AccessDeniedException) {
                logger.w(exception) { NOT_HEARD }
                MeetingError.NotAllowed(voice)
            } catch (exception: IOException) {
                logger.w(exception) { NOT_HEARD }
                if (device == null) MeetingError.NoDevice(voice) else MeetingError.NotOpen(voice)
            } catch (error: LinkageError) {
                logger.w(error) { NOT_HEARD }
                MeetingError.NotSupported(voice)
            }
        }

    /** Hears [device] until the system uses another one, and gives that one. */
    private suspend fun hear(
        system: SoundSystem,
        voice: MeetingVoice,
        device: String,
        onSamples: suspend (ByteArray) -> Unit
    ): String? = system.open(voice, device).use { track ->
        var asked = timeSource.markNow()
        var used: String? = device

        while (used == device && track.isOpen) {
            currentCoroutineContext().ensureActive()
            val heard = track.next()
            if (heard.isNotEmpty()) onSamples(heard)

            if (asked.elapsedNow() >= ASK_EVERY) {
                used = system.deviceOf(voice)
                asked = timeSource.markNow()
            }
        }

        if (used == device) system.deviceOf(voice) else used
    }

    private companion object {
        const val LOG_TAG = "DeviceSound"
        const val NOT_HEARD = "The sound cannot be heard"
        val ASK_EVERY = 1.seconds
    }
}
