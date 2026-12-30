package app.notekea.feature.meetings.di

import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.meetings.data.DeviceSound
import app.notekea.feature.meetings.data.LlamaSpeechReader
import app.notekea.feature.meetings.data.OkioMeetingStore
import app.notekea.feature.meetings.data.SoundSystem
import app.notekea.feature.meetings.data.linux.PulseConnection
import app.notekea.feature.meetings.data.macos.MacSoundSystem
import app.notekea.feature.meetings.data.windows.WindowsSoundSystem
import app.notekea.feature.meetings.domain.MeetingSound
import app.notekea.feature.meetings.domain.MeetingStore
import app.notekea.feature.meetings.domain.SpeechReader
import java.nio.file.Path
import kotlin.time.TimeSource
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose

private const val APP_NAME = "Notekea"
private const val RECORDINGS_FOLDER = "recordings"
private const val NATIVE_FOLDER = "natives"

val jvmMeetingsModule = module {
    single<MeetingStore> {
        OkioMeetingStore(
            fileSystem = FileSystem.SYSTEM,
            root = get<PlatformConventions>().appDataDirectory.toPath() / RECORDINGS_FOLDER,
            dispatchers = get()
        )
    }

    single<MeetingSound> {
        DeviceSound(
            connect = soundSystemOf(get<PlatformConventions>().operatingSystem),
            dispatchers = get(),
            timeSource = TimeSource.Monotonic
        )
    }

    single {
        LlamaSpeechReader(
            folder = get(),
            nativeFolder = Path.of(get<PlatformConventions>().appDataDirectory, NATIVE_FOLDER).toString(),
            dispatchers = get(),
            turn = get()
        )
    } onClose { it?.close() } bind SpeechReader::class
}

internal fun soundSystemOf(operatingSystem: OperatingSystem): () -> SoundSystem = when (operatingSystem) {
    OperatingSystem.LINUX -> ({ PulseConnection(APP_NAME) })
    OperatingSystem.MACOS -> ::MacSoundSystem
    OperatingSystem.WINDOWS -> ::WindowsSoundSystem
}
