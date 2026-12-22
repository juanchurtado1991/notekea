package app.notekea.core.preferences.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.preferences.domain.LineWidth
import app.notekea.core.preferences.domain.WebUpdateEvery
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * [AppPreferencesStore] on Multiplatform Settings, `app.*` keys beside the appearance's; read on the first
 * [observe] and then held, so every window sees each [save] at once.
 */
class SettingsAppPreferencesStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : AppPreferencesStore {
    private val held = HeldSetting(dispatchers, ::read, ::write)

    override fun observe(): Flow<AppPreferences> = held.observe()

    override suspend fun save(preferences: AppPreferences) = held.save(preferences)

    private fun write(preferences: AppPreferences) {
        settings.putString(LANGUAGE_KEY, preferences.language.id)
        settings.putBoolean(OPENS_LAST_VAULT_KEY, preferences.opensLastVault)
        settings.putInt(TEXT_SIZE_KEY, preferences.textSize)
        settings.putString(LINE_WIDTH_KEY, preferences.lineWidth.id)
        settings.putBoolean(SEEN_WELCOME_KEY, preferences.hasSeenWelcome)
        settings.putString(WEB_UPDATE_KEY, preferences.webUpdate.id)
        settings.putBoolean(CHAT_MEMORY_KEY, preferences.chatMemory)
        settings.putBoolean(ASKS_BEFORE_PAGES_KEY, preferences.asksBeforePages)
    }

    private fun read(): AppPreferences = AppPreferences(
        AppLanguage.fromId(settings.getStringOrNull(LANGUAGE_KEY)),
        settings.getBoolean(OPENS_LAST_VAULT_KEY, true),
        settings.getInt(
            TEXT_SIZE_KEY,
            AppPreferences.DEFAULT_TEXT_SIZE
        ),
        LineWidth.fromId(settings.getStringOrNull(LINE_WIDTH_KEY)),
        settings.getBoolean(SEEN_WELCOME_KEY, false),
        WebUpdateEvery.fromId(settings.getStringOrNull(WEB_UPDATE_KEY)),
        settings.getBoolean(CHAT_MEMORY_KEY, true),
        settings.getBoolean(ASKS_BEFORE_PAGES_KEY, false)
    )

    private companion object {
        const val LANGUAGE_KEY = "app.language"
        const val CHAT_MEMORY_KEY = "chat.memory"
        const val ASKS_BEFORE_PAGES_KEY = "chat.asks_before_pages"
        const val OPENS_LAST_VAULT_KEY = "app.opens_last_vault"
        const val TEXT_SIZE_KEY = "app.editor_text_size"
        const val LINE_WIDTH_KEY = "app.editor_line_width"
        const val SEEN_WELCOME_KEY = "app.has_seen_welcome"
        const val WEB_UPDATE_KEY = "app.web_update"
    }
}
