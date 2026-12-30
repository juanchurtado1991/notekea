package app.notekea.feature.settings.domain

import app.notekea.core.settings.domain.SettingsTopic
import kotlinx.coroutines.flow.Flow

fun interface SettingsHelpSource {
    fun answer(
        question: String,
        topic: SettingsTopic,
        history: List<SettingsHelpExchange>
    ): Flow<SettingsHelpStep>
}
