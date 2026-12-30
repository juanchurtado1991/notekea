package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath

fun interface FilePosters {
    suspend fun of(vaultPath: String, path: RelativePath): ByteArray?

    companion object {
        fun has(path: RelativePath): Boolean = FilesShownHere.isVideo(path) || FilesShownHere.isPdf(path)
    }
}
