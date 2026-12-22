package app.notekea.core.data

import com.ghost.serialization.exception.GhostJsonException

/** What [read] makes of a JSON text; null when the text is not the JSON it asks Ghost for. */
internal inline fun <T> jsonOrNull(read: () -> T): T? = try {
    read()
} catch (_: GhostJsonException) {
    null
}
