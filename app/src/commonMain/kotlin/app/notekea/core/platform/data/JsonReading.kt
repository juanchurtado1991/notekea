package app.notekea.core.platform.data

import com.ghost.serialization.exception.GhostJsonException

internal inline fun <T> jsonOrNull(read: () -> T): T? = try {
    read()
} catch (_: GhostJsonException) {
    null
}
