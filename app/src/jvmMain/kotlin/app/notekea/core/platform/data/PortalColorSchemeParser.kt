package app.notekea.core.platform.data

class PortalColorSchemeParser {
    fun isDark(output: String): Boolean? {
        val isChange = CHANGE_MARK in output
        if (isChange && SETTING !in output) return null

        return when (VALUE.find(output)?.groupValues?.get(index = 1)) {
            DARK -> true
            LIGHT -> false
            else -> null
        }
    }

    companion object {
        private const val CHANGE_MARK = "SettingChanged"
        private const val DARK = "1"
        private const val LIGHT = "2"
        private const val SETTING = "'org.freedesktop.appearance', 'color-scheme'"
        private val VALUE = Regex("<uint32 (\\d+)>")
    }
}
