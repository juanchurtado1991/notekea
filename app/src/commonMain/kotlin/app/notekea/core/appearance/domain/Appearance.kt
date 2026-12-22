package app.notekea.core.appearance.domain

/** [usesSystemAccent]: the system's accent color in place of the theme's (macOS and Windows). */
data class Appearance(
    val theme: ColorTheme = ColorTheme.DEFAULT,
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val reduceMotion: Boolean = false,
    val usesSystemAccent: Boolean = false
)
