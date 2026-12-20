package app.notekea.core.notes.data

import app.notekea.core.domain.StringPatterns
import com.russhwolf.settings.Settings

/** The lines kept under [key], one a line and the empty ones left out; none when the key is not set. */
fun Settings.getLines(key: String): List<String> = getStringOrNull(key = key)
    .orEmpty()
    .split(StringPatterns.NEW_LINE)
    .filter { it.isNotEmpty() }

/** [lines] kept under [key], one a line; no line removes the key, so a vault with nothing kept leaves nothing. */
fun Settings.putLinesOrRemove(key: String, lines: List<String>) {
    if (lines.isEmpty()) {
        remove(key = key)
    } else {
        putString(
            key = key,
            value = lines.joinToString(separator = StringPatterns.NEW_LINE)
        )
    }
}
