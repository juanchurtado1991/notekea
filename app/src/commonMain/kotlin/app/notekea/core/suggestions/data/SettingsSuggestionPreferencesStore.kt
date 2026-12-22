package app.notekea.core.suggestions.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.preferences.data.HeldSetting
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.core.suggestions.domain.SuggestionPreferences
import app.notekea.core.suggestions.domain.SuggestionPreferencesStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.Flow

/**
 * [SuggestionPreferencesStore] on Multiplatform Settings under `suggestions.*` keys; sets are written one item per
 * line.
 */
class SettingsSuggestionPreferencesStore(
    private val settings: Settings,
    dispatchers: AppDispatchers
) : SuggestionPreferencesStore {
    private val held = HeldSetting(dispatchers, ::read, ::write)

    override fun observe(): Flow<SuggestionPreferences> = held.observe()

    override suspend fun update(change: (SuggestionPreferences) -> SuggestionPreferences) = held.update(change)

    private fun write(preferences: SuggestionPreferences) {
        val off = SuggestionKind.entries - preferences.kinds

        settings.putString(
            KINDS_OFF_KEY,
            off.joinToString(LINE) { it.name }
        )

        settings.putBoolean(SHOWS_TIPS_KEY, preferences.showsTips)

        settings.putString(
            LEARNT_KEY,
            preferences.learnt.joinToString(LINE)
        )

        settings.putString(
            TIP_KEY,
            preferences.tip.orEmpty()
        )

        settings.putString(
            TIP_SINCE_KEY,
            preferences.tipSince?.iso.orEmpty()
        )
    }

    private fun read(): SuggestionPreferences {
        val off = linesOf(KINDS_OFF_KEY)

        return SuggestionPreferences(
            SuggestionKind
                .entries
                .filterNot {
                    it.name in off
                }.toSet(),
            settings.getBoolean(SHOWS_TIPS_KEY, true),
            linesOf(LEARNT_KEY),
            settings.getStringOrNull(TIP_KEY)?.takeIf { it.isNotEmpty() },
            settings.getStringOrNull(TIP_SINCE_KEY)?.let {
                CalendarDate.ofIso(it)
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
