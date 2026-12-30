package app.notekea.feature.meetings.di

import app.notekea.feature.meetings.data.CoroutineMeetingRecorder
import app.notekea.feature.meetings.data.CoroutineMeetingWriter
import app.notekea.feature.meetings.data.CoroutineSpeechModelInstaller
import app.notekea.feature.meetings.domain.HearAgainUseCase
import app.notekea.feature.meetings.domain.MeetingRecorder
import app.notekea.feature.meetings.domain.MeetingWriter
import app.notekea.feature.meetings.domain.PlanTurnsUseCase
import app.notekea.feature.meetings.domain.SpeechModelInstaller
import app.notekea.feature.meetings.domain.WriteMeetingUseCase
import app.notekea.feature.meetings.presentation.MeetingsViewModel
import kotlin.time.TimeSource
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose

val meetingsModule = module {
    factoryOf(::PlanTurnsUseCase)
    factoryOf(::HearAgainUseCase)
    factoryOf(::WriteMeetingUseCase)

    single {
        CoroutineMeetingRecorder(
            sound = get(),
            store = get(),
            dispatchers = get(),
            clock = get(),
            timeSource = TimeSource.Monotonic
        )
    } onClose { it?.close() } bind MeetingRecorder::class

    single {
        CoroutineMeetingWriter(writeMeeting = get(), dispatchers = get())
    } onClose { it?.close() } bind MeetingWriter::class

    single {
        CoroutineSpeechModelInstaller(
            downloadFiles = get(),
            storage = get(),
            dispatchers = get(),
            clock = get()
        )
    } onClose { it?.close() } bind SpeechModelInstaller::class

    viewModel { parameters ->
        MeetingsViewModel(
            vaultPath = parameters.get(),
            recorder = get(),
            writer = get(),
            store = get(),
            modelInstaller = get(),
            localCalendar = get()
        )
    }
}
