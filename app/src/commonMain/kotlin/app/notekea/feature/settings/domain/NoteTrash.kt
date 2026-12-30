package app.notekea.feature.settings.domain

import app.notekea.core.common.files.RelativePath

fun interface NoteTrash {
    suspend fun moveToTrash(vaultPath: String, path: RelativePath): Boolean
}
