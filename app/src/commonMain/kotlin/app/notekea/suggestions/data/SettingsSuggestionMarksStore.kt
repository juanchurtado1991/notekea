package app.notekea.suggestions.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.suggestions.domain.SuggestionMarks
import app.notekea.suggestions.domain.SuggestionMarksStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

/**
 * [SuggestionMarksStore] on Multiplatform Settings: one key per vault, a mark a line (`dismissed|id`,
 * `snoozed|2026-12-12|id`, `seen|id`).
 */
class SettingsSuggestionMarksStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : SuggestionMarksStore {
    override suspend fun read(
        vaultPath: String
    ): SuggestionMarks = withContext(context = dispatchers.io) {
        val lines = settings
            .getStringOrNull(key = keyOf(vaultPath = vaultPath))
            .orEmpty()
            .split(LINE)

        SuggestionMarks(
            dismissed = idsOf(lines = lines, mark = DISMISSED),
            snoozed = lines
                .filter { it.startsWith(prefix = SNOOZED + SEPARATOR) }
                .mapNotNull { snoozeOf(line = it) }
                .toMap(),
            seen = idsOf(lines = lines, mark = SEEN)
        )
    }

    override suspend fun write(
        vaultPath: String,
        marks: SuggestionMarks
    ) = withContext(context = dispatchers.io) {
        val lines = marks.dismissed.map {
            DISMISSED + SEPARATOR + it
        } +
            marks.snoozed.map { (id, until) ->
                SNOOZED + SEPARATOR + until.iso + SEPARATOR + id
            } +
            marks.seen.map {
                SEEN + SEPARATOR + it
            }

        settings.putString(
            key = keyOf(vaultPath = vaultPath),
            value = lines.joinToString(separator = LINE)
        )
    }

    private fun idsOf(lines: List<String>, mark: String): Set<String> = lines
        .filter { it.startsWith(prefix = mark + SEPARATOR) }
        .map { it.removePrefix(prefix = mark + SEPARATOR) }
        .toSet()

    private fun snoozeOf(line: String): Pair<String, CalendarDate>? {
        val rest = line.removePrefix(prefix = SNOOZED + SEPARATOR)

        val until =
            CalendarDate.ofIso(text = rest.substringBefore(delimiter = SEPARATOR)) ?: return null

        return rest.substringAfter(delimiter = SEPARATOR) to until
    }

    private fun keyOf(
        vaultPath: String
    ): String = KEY_PREFIX + VaultKeyHash.of(vaultPath = vaultPath)

    private companion object {
        const val KEY_PREFIX = "suggestions.vault."
        const val LINE = "\n"
        const val SEPARATOR = "|"
        const val DISMISSED = "dismissed"
        const val SNOOZED = "snoozed"
        const val SEEN = "seen"
    }
}
