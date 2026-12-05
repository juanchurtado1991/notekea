package app.notekea.core.suggestions.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.preferences.data.HeldSetting
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.core.suggestions.domain.SuggestionPreferences
import app.notekea.core.suggestions.domain.SuggestionPreferencesStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.Flow

/** [SuggestionPreferencesStore] on Multiplatform Settings, `suggestions.*` keys; sets written one a line. */
class SettingsSuggestionPreferencesStore(
    private val settings: Settings,
    dispatchers: AppDispatchers
) : SuggestionPreferencesStore {
    private val held = HeldSetting(dispatchers = dispatchers, read = ::read, write = ::write)

    override fun observe(): Flow<SuggestionPreferences> = held.observe()

    override suspend fun update(change: (SuggestionPreferences) -> SuggestionPreferences) =
        held.update(change = change)

    private fun write(preferences: SuggestionPreferences) {
        val off = SuggestionKind.entries - preferences.kinds

        settings.putString(
            key = KINDS_OFF_KEY,
            value = off.joinToString(separator = LINE) { it.name }
        )

        settings.putBoolean(key = SHOWS_TIPS_KEY, value = preferences.showsTips)

        settings.putString(
            key = LEARNT_KEY,
            value = preferences.learnt.joinToString(separator = LINE)
        )

        settings.putString(
            key = TIP_KEY,
            value = preferences.tip.orEmpty()
        )

        settings.putString(
            key = TIP_SINCE_KEY,
            value = preferences.tipSince?.iso.orEmpty()
        )
    }

    private fun read(): SuggestionPreferences {
        val off = linesOf(key = KINDS_OFF_KEY)

        return SuggestionPreferences(
            kinds = SuggestionKind
                .entries
                .filterNot {
                    it.name in off
                }
                .toSet(),
            showsTips = settings.getBoolean(key = SHOWS_TIPS_KEY, defaultValue = true),
            learnt = linesOf(key = LEARNT_KEY),
            tip = settings.getStringOrNull(key = TIP_KEY)?.takeIf { it.isNotEmpty() },
            tipSince = settings.getStringOrNull(key = TIP_SINCE_KEY)?.let {
                CalendarDate.ofIso(text = it)
            }
        )
    }

    private fun linesOf(key: String): Set<String> = settings
        .getStringOrNull(key = key)
        .orEmpty()
        .split(LINE)
        .filter { it.isNotBlank() }
        .toSet()

    private companion object {
        const val KINDS_OFF_KEY = "suggestions.kinds_off"
        const val SHOWS_TIPS_KEY = "suggestions.shows_tips"
        const val LEARNT_KEY = "suggestions.tips_learnt"
        const val TIP_KEY = "suggestions.tip"
        const val TIP_SINCE_KEY = "suggestions.tip_since"
        const val LINE = "\n"
    }
}
