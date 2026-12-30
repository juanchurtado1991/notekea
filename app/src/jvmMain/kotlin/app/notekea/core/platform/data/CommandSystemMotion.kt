package app.notekea.core.platform.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.SystemMotion
import kotlinx.coroutines.withContext

class CommandSystemMotion(
    private val operatingSystem: OperatingSystem,
    private val dispatchers: AppDispatchers,
    internal val run: (List<String>) -> String? = ::readCommandText
) : SystemMotion {
    override suspend fun isReduced(): Boolean = withContext(dispatchers.io) {
        when (operatingSystem) {
            OperatingSystem.LINUX -> {
                run(LINUX_COMMAND)?.contains(other = LINUX_ANIMATIONS_OFF) ==
                    true
            }

            OperatingSystem.MACOS -> {
                run(MACOS_COMMAND)?.trim() == MACOS_REDUCED
            }

            OperatingSystem.WINDOWS -> {
                run(WINDOWS_COMMAND)?.trim()?.endsWith(suffix = WINDOWS_ANIMATIONS_OFF) == true
            }
        }
    }

    companion object {
        private const val LINUX_ANIMATIONS_OFF = "<false>"
        private const val MACOS_REDUCED = "1"
        private const val WINDOWS_ANIMATIONS_OFF = " 0"
        private val LINUX_COMMAND = listOf(
            "gdbus",
            "call",
            "--session",
            "--dest",
            "org.freedesktop.portal.Desktop",
            "--object-path",
            "/org/freedesktop/portal/desktop",
            "--method",
            "org.freedesktop.portal.Settings.ReadOne",
            "org.gnome.desktop.interface",
            "enable-animations"
        )
        private val MACOS_COMMAND = listOf("defaults", "read", "com.apple.universalaccess", "reduceMotion")
        private val WINDOWS_COMMAND = listOf(
            "reg",
            "query",
            "HKCU\\Control Panel\\Desktop\\WindowMetrics",
            "/v",
            "MinAnimate"
        )
    }
}
