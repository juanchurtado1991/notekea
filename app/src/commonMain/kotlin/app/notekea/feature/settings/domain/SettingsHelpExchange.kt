package app.notekea.feature.settings.domain

import app.notekea.core.settings.domain.SettingsPlace

data class SettingsHelpExchange(
    val question: String,
    val reply: String,
    val place: SettingsPlace? = null
)
