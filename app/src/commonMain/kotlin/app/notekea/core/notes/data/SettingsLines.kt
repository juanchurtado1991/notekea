package app.notekea.core.notes.data

import app.notekea.core.common.StringPatterns
import com.russhwolf.settings.Settings

fun Settings.getLines(key: String): List<String> = getStringOrNull(key = key)
    .orEmpty()
    .split(StringPatterns.NEW_LINE)
    .filter { it.isNotEmpty() }

/** No lines is written as empty, so the key stays set. */
fun Settings.putLines(key: String, lines: List<String>) = putString(key, lines.joinToString(StringPatterns.NEW_LINE))

fun Settings.putLinesOrRemove(key: String, lines: List<String>) =
    if (lines.isEmpty()) remove(key) else putLines(key, lines)
