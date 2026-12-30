package app.notekea.core.notes.domain.templates

import app.notekea.core.common.files.RelativePath

fun interface TodayNote {
    suspend fun open(vaultPath: String): RelativePath?
}
