package app.notekea.feature.editor.domain.attachments

import app.notekea.core.common.files.RelativePath

fun interface FilePosters {
    suspend fun of(vaultPath: String, path: RelativePath): ByteArray?

    companion object {
        fun has(path: RelativePath): Boolean = FilesShownHere.isVideo(path) || FilesShownHere.isPdf(path)
    }
}
