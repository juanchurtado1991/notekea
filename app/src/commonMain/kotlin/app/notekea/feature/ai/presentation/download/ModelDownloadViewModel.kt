package app.notekea.feature.ai.presentation.download

import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.ai.domain.ModelInstaller

class ModelDownloadViewModel(private val installer: ModelInstaller) :
    BaseViewModel<ModelDownloadState, ModelDownloadIntent, ModelDownloadEffect>(ModelDownloadState()) {

    init {
        launchGuarded({
            logger.w(it) { FOLLOW_FAILED_MESSAGE }
        }) {
            installer.session.collect { session ->
                reduce { it.copy(session) }
            }
        }
    }

    override fun handleIntent(intent: ModelDownloadIntent) {
        when (intent) {
            ModelDownloadIntent.OnOpen -> emit(ModelDownloadEffect.OpenSettings)
        }
    }

    private companion object {
        const val FOLLOW_FAILED_MESSAGE = "The model's installation could not be followed"
    }
}
