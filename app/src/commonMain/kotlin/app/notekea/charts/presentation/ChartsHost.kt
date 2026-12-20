package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelHost
import kotlinx.coroutines.Job

/**
 * What the charts' parts share with [ChartsViewModel], besides the [ViewModelHost]: work whose failure is only logged
 * ([launchLogged], with what failed), and a chart read from its file ([read], null when it is not one).
 */
internal interface ChartsHost : ViewModelHost<ChartsState, ChartsEffect> {
    fun launchLogged(message: String, block: suspend () -> Unit): Job

    suspend fun read(path: RelativePath): Chart?
}
