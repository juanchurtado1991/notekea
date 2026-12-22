package app.notekea.core.notes.domain.templates

import app.notekea.core.notes.domain.RelativePath

/** Made from its template when missing; null when it cannot be. */
fun interface TodayNote {
    suspend fun open(vaultPath: String): RelativePath?
}
