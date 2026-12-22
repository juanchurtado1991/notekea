package app.notekea.core.notes.data

import app.notekea.core.domain.StringPatterns
import com.russhwolf.settings.Settings

/** Empty lines are left out; none when the key is not set. */
fun Settings.getLines(key: String): List<String> = getStringOrNull(key = key)
    .orEmpty()
    .split(StringPatterns.NEW_LINE)
    .filter { it.isNotEmpty() }

/** No lines is written empty, so the key is still set. */
fun Settings.putLines(key: String, lines: List<String>) = putString(key, lines.joinToString(StringPatterns.NEW_LINE))

/** No lines removes the key. */
fun Settings.putLinesOrRemove(key: String, lines: List<String>) =
    if (lines.isEmpty()) remove(key) else putLines(key, lines)
