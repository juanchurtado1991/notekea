package app.notekea.feature.settings.presentation.about.update

import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.settings.domain.update.CheckForUpdatesUseCase
import app.notekea.feature.settings.domain.update.UpdateError

class UpdateViewModel(private val checkForUpdates: CheckForUpdatesUseCase) :
    BaseViewModel<UpdateState, UpdateIntent, Nothing>(UpdateState()) {

    override fun handleIntent(intent: UpdateIntent) {
        when (intent) {
            UpdateIntent.OnCheck -> check()
        }
    }

    private fun check() {
        if (state.value.isChecking) return
        reduce { UpdateState(isChecking = true) }

        launchGuarded(::showUnexpectedError) {
            val outcome = checkForUpdates()
            reduce { UpdateState(check = outcome.valueOrNull(), error = outcome.errorOrNull()) }
        }
    }

    private fun showUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { UpdateState(error = UpdateError.NoAnswer) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error checking for updates"
    }
}
