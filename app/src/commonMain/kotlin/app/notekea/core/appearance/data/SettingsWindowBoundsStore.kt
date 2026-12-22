package app.notekea.core.appearance.data

import app.notekea.core.appearance.domain.WindowBounds
import app.notekea.core.appearance.domain.WindowBoundsStore
import app.notekea.core.domain.AppDispatchers
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

/** [WindowBoundsStore] on Multiplatform Settings, the same for every vault: `app.window_*`. */
class SettingsWindowBoundsStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : WindowBoundsStore {
    override suspend fun bounds(): WindowBounds? = withContext(dispatchers.io) {
        val width = settings.getIntOrNull(WIDTH_KEY)
        val height = settings.getIntOrNull(HEIGHT_KEY)
        if (width == null || height == null) return@withContext null

        WindowBounds(
            width,
            height,
            xDp = settings.getIntOrNull(X_KEY),
            yDp = settings.getIntOrNull(Y_KEY),
            isMaximized = settings.getBoolean(MAXIMIZED_KEY, false)
        )
    }

    override suspend fun save(bounds: WindowBounds) = withContext(dispatchers.io) {
        settings.putInt(WIDTH_KEY, bounds.widthDp)
        settings.putInt(HEIGHT_KEY, bounds.heightDp)
        putOrRemove(X_KEY, bounds.xDp)
        putOrRemove(Y_KEY, bounds.yDp)
        settings.putBoolean(MAXIMIZED_KEY, bounds.isMaximized)
    }

    private fun putOrRemove(key: String, value: Int?) {
        if (value == null) {
            settings.remove(key)
        } else {
            settings.putInt(key, value)
        }
    }

    private companion object {
        const val HEIGHT_KEY = "app.window_height"
        const val MAXIMIZED_KEY = "app.window_maximized"
        const val WIDTH_KEY = "app.window_width"
        const val X_KEY = "app.window_x"
        const val Y_KEY = "app.window_y"
    }
}
