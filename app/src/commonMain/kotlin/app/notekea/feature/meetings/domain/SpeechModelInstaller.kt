package app.notekea.feature.meetings.domain

import kotlinx.coroutines.flow.StateFlow

interface SpeechModelInstaller {
    val state: StateFlow<SpeechModelState>

    fun start()

    fun pause()

    fun cancel()

    fun delete()
}
