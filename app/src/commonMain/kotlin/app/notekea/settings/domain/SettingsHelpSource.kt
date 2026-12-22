package app.notekea.settings.domain

import app.notekea.core.settings.domain.SettingsTopic
import kotlinx.coroutines.flow.Flow

/**
 * Ask about Settings: answers [question] from the app's guide with the chat model, about the open section ([topic]), in
 * the question's language, with [history] so a follow-up knows what "it" was.
 */
fun interface SettingsHelpSource {
    fun answer(
        question: String,
        topic: SettingsTopic,
        history: List<SettingsHelpExchange>
    ): Flow<SettingsHelpStep>
}
