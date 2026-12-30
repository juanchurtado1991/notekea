package app.notekea.ai.presentation

import app.notekea.ai.domain.ModelInstaller
import app.notekea.core.presentation.BaseViewModel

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
