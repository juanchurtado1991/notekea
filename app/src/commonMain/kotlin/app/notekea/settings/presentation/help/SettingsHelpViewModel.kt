package app.notekea.settings.presentation.help

import app.notekea.core.llm.domain.ModelReadinessSource
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.core.settings.domain.SettingsTopic
import app.notekea.settings.domain.FindSettingUseCase
import app.notekea.settings.domain.SettingsHelpError
import app.notekea.settings.domain.SettingsHelpExchange
import app.notekea.settings.domain.SettingsHelpSource
import app.notekea.settings.domain.SettingsHelpStep
import kotlinx.coroutines.Job

/**
 * Ask about Settings: the [helper] answers a question about the open section with the earlier ones, and the setting it
 * is about ([findSetting]) is shown before the reply; Show shows it again. Asking follows [modelReadiness], as the chat
 * does.
 */
class SettingsHelpViewModel(
    private val helper: SettingsHelpSource,
    private val findSetting: FindSettingUseCase,
    modelReadiness: ModelReadinessSource
) : BaseViewModel<SettingsHelpState, SettingsHelpIntent, Nothing>(
        SettingsHelpState()
    ) {
    private var answer: Job? = null

    init {
        launchLogged(READINESS_MESSAGE) {
            modelReadiness.observe().collect { model ->
                reduce { it.copy(model = model) }
            }
        }
    }

    override fun handleIntent(intent: SettingsHelpIntent) {
        when (intent) {
            is SettingsHelpIntent.OnDraftChange -> reduce { it.copy(draft = intent.text) }
            is SettingsHelpIntent.OnAsk -> ask(intent.topic)
            SettingsHelpIntent.OnStop -> stop()
            is SettingsHelpIntent.OnShow -> spotlight(intent.place)
            SettingsHelpIntent.OnClose -> close()
        }
    }

    private fun ask(topic: SettingsTopic) {
        val current = state.value
        if (!current.canAsk) return
        val question = current.draft.trim()
        val history = current.exchanges

        reduce {
            it.copy(
                history + SettingsHelpExchange(
                    question,
                    ""
                ),
                "",
                true,
                null
            )
        }

        answer = launchGuarded(::failed) {
            val asked = findSetting(question)
            asked?.let { shown(it) }

            helper
                .answer(question = question, topic = topic, history = history)
                .collect { step -> show(step) }

            // Still answering: a new question would take the last one's place while its setting is looked for.
            if (asked == null) shownByReply(topic)
            reduce { it.copy(isAnswering = false) }
        }
    }

    private fun show(step: SettingsHelpStep) {
        when (step) {
            is SettingsHelpStep.Reply -> written(step.text)
            is SettingsHelpStep.Failed -> reduce { it.copy(error = step.error) }
        }
    }

    private fun written(text: String) {
        reduce {
            it.copy(
                it.exchanges.dropLast(n = 1) + it.exchanges.last().copy(reply = text)
            )
        }
    }

    // Where the question is about none, the one its reply is about, and only of the section open: a reply never makes
    // the dialog jump to another.
    private suspend fun shownByReply(topic: SettingsTopic) {
        val reply = state.value.exchanges.lastOrNull()?.reply ?: return
        findSetting(reply, SettingsPlace.entries.filter { it.topic == topic })?.let { shown(it) }
    }

    /** [place] is the setting of the last question, and is shown. */
    private fun shown(place: SettingsPlace) {
        reduce {
            it.copy(
                it.exchanges.dropLast(n = 1) + it.exchanges.last().copy(place = place)
            )
        }

        spotlight(place)
    }

    private fun spotlight(place: SettingsPlace) {
        reduce {
            it.copy(
                spotlight = SettingsSpotlight(
                    place,
                    (it.spotlight?.serial ?: 0) + 1
                )
            )
        }
    }

    private fun stop() {
        answer?.cancel()
        reduce { it.copy(isAnswering = false) }
    }

    // Kept for the dialog's next opening, an old spotlight moved it to that setting's section.
    private fun close() {
        answer?.cancel()
        reduce { it.copy(isAnswering = false, spotlight = null) }
    }

    // Any failure says so under the question, not only the model's: an empty reply told nothing.
    private fun failed(throwable: Throwable) {
        logger.w(throwable) { FAILED_MESSAGE }
        reduce { it.copy(isAnswering = false, error = SettingsHelpError.ModelFailed) }
    }

    private companion object {
        const val FAILED_MESSAGE = "Settings help failed"
        const val READINESS_MESSAGE = "Settings help could not follow the model"
    }
}
