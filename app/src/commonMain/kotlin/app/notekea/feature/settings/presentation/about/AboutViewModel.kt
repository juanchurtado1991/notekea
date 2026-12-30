package app.notekea.feature.settings.presentation.about

import app.notekea.core.logging.domain.TextClipboard
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.settings.domain.GetDiagnosticsUseCase

class AboutViewModel(
    private val getDiagnostics: GetDiagnosticsUseCase,
    private val clipboard: TextClipboard
) : BaseViewModel<AboutState, AboutIntent, Nothing>(AboutState()) {

    override fun handleIntent(intent: AboutIntent) {
        when (intent) {
            AboutIntent.OnCopyDiagnostics -> {
                launchGuarded(::showUnexpectedError) {
                    clipboard.copy(getDiagnostics())
                    reduce { it.copy(true, false) }
                }
            }
        }
    }

    private fun showUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(false, true) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error copying the diagnostics"
    }
}
