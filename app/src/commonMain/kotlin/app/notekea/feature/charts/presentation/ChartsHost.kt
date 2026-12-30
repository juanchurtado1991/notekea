package app.notekea.feature.charts.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.ui.mvi.ViewModelHost
import app.notekea.feature.charts.domain.Chart
import kotlinx.coroutines.Job

internal interface ChartsHost : ViewModelHost<ChartsState, ChartsEffect> {
    fun launchLogged(message: String, block: suspend () -> Unit): Job

    suspend fun read(path: RelativePath): Chart?
}
