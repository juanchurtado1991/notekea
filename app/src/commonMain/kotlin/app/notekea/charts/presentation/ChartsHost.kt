package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelHost
import kotlinx.coroutines.Job

internal interface ChartsHost : ViewModelHost<ChartsState, ChartsEffect> {
    fun launchLogged(message: String, block: suspend () -> Unit): Job

    suspend fun read(path: RelativePath): Chart?
}
