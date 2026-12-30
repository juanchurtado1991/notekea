package app.notekea.feature.meetings.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeSpeechModelInstaller : SpeechModelInstaller {
    override val state = MutableStateFlow(SpeechModelState(1_000, false))

    override fun start() = state.update { it.copy(isInstalled = true) }

    override fun pause() = Unit

    override fun cancel() = Unit

    override fun delete() = state.update { it.copy(isInstalled = false) }
}
