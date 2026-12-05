package app.notekea.core.notes.domain.templates

import app.notekea.core.notes.domain.RelativePath

/** Today's daily note of a vault, made from its template when it does not exist yet; null when it cannot be. */
fun interface TodayNote {
    suspend fun open(vaultPath: String): RelativePath?
}
