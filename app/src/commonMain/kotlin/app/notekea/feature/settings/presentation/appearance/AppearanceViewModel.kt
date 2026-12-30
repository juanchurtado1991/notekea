package app.notekea.feature.settings.presentation.appearance

import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.appearance.domain.AppearanceStore
import app.notekea.core.ui.mvi.BaseViewModel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AppearanceViewModel(
    private val appearanceStore: AppearanceStore
) : BaseViewModel<AppearanceState, AppearanceIntent, Nothing>(AppearanceState()) {

    private val saves = Mutex()

    init {
        launchGuarded(::logUnexpectedError) {
            appearanceStore.observe().collect { appearance ->
                reduce { it.copy(appearance) }
            }
        }
    }

    override fun handleIntent(intent: AppearanceIntent) {
        when (intent) {
            is AppearanceIntent.OnThemeChoose -> {
                save { it.copy(intent.theme) }
            }

            is AppearanceIntent.OnModeChoose -> {
                save { it.copy(mode = intent.mode) }
            }

            AppearanceIntent.OnReduceMotionToggle -> {
                save { it.copy(reduceMotion = !it.reduceMotion) }
            }

            AppearanceIntent.OnSystemAccentToggle -> {
                save { it.copy(usesSystemAccent = !it.usesSystemAccent) }
            }

            is AppearanceIntent.OnFlushRequest -> {
                launchLogged(UNEXPECTED_ERROR_MESSAGE) {
                    saves.withLock { intent.done.complete(Unit) }
                }
            }
        }
    }

    private fun save(change: (Appearance) -> Appearance) {
        reduce { it.copy(hasSaveFailed = false) }

        launchGuarded(::logUnexpectedError) {
            saves.withLock { appearanceStore.update(change) }
        }
    }

    private fun logUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(hasSaveFailed = true) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error with the appearance"
    }
}
