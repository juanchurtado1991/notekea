package app.notekea.core.platform.domain

/** What this start found of the settings' file: null when it was read as it was left. */
interface SettingsHealth {
    val damage: SettingsDamage?
}

enum class SettingsDamage { RESTORED, LOST }
