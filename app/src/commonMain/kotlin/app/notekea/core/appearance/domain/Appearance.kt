package app.notekea.core.appearance.domain

data class Appearance(
    val theme: ColorTheme = ColorTheme.DEFAULT,
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val reduceMotion: Boolean = false,
    val usesSystemAccent: Boolean = false
)
