package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * A small picture of a file for its card in a note: a PDF's first page, or a video's first non-black frame; null when
 * there is none.
 */
fun interface FilePosters {
    suspend fun of(vaultPath: String, path: RelativePath): ByteArray?

    companion object {
        fun has(path: RelativePath): Boolean = FilesShownHere.isVideo(path) || FilesShownHere.isPdf(path)
    }
}
