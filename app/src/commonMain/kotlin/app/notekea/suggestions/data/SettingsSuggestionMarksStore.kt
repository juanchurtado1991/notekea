package app.notekea.suggestions.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.core.notes.data.getLines
import app.notekea.core.notes.data.putLinesOrRemove
import app.notekea.suggestions.domain.SuggestionMarks
import app.notekea.suggestions.domain.SuggestionMarksStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

/**
 * [SuggestionMarksStore] on Multiplatform Settings: one key per vault, a mark a line (`dismissed|id`,
 * `snoozed|2026-12-12|id`); another kind of line, as an older version wrote, is left out.
 */
class SettingsSuggestionMarksStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : SuggestionMarksStore {
    override suspend fun read(
        vaultPath: String
    ): SuggestionMarks = withContext(dispatchers.io) {
        val lines = settings.getLines(keyOf(vaultPath))

        SuggestionMarks(
            idsOf(lines, DISMISSED),
            lines
                .filter { it.startsWith(SNOOZED + SEPARATOR) }
                .mapNotNull { snoozeOf(it) }
                .toMap()
        )
    }

    override suspend fun write(
        vaultPath: String,
        marks: SuggestionMarks
    ) = withContext(dispatchers.io) {
        val lines = marks.dismissed.map {
            DISMISSED + SEPARATOR + it
        } +
            marks.snoozed.map { (id, until) ->
                SNOOZED + SEPARATOR + until.iso + SEPARATOR + id
            }

        settings.putLinesOrRemove(keyOf(vaultPath), lines)
    }

    private fun idsOf(lines: List<String>, mark: String): Set<String> = lines
        .filter { it.startsWith(mark + SEPARATOR) }
        .map { it.removePrefix(mark + SEPARATOR) }
        .toSet()

    private fun snoozeOf(line: String): Pair<String, CalendarDate>? {
        val rest = line.removePrefix(SNOOZED + SEPARATOR)
        val until = CalendarDate.ofIso(rest.substringBefore(SEPARATOR)) ?: return null
        return rest.substringAfter(SEPARATOR) to until
    }

    private fun keyOf(vaultPath: String): String = VaultKeyHash.keyOf(
        KEY_PREFIX,
        vaultPath
    )

    private companion object {
        const val KEY_PREFIX = "suggestions.vault."
        const val SEPARATOR = "|"
        const val DISMISSED = "dismissed"
        const val SNOOZED = "snoozed"
    }
}
