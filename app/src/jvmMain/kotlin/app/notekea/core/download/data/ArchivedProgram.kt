package app.notekea.core.download.data

import app.notekea.core.download.domain.DownloadFile

/**
 * A program that comes in a zip ([archive]): [program], under [folderInside] of it, unpacked with the entries beside
 * it that [isWanted] in a folder named after its [version].
 */
class ArchivedProgram(
    val archive: DownloadFile,
    val version: String,
    val program: String,
    val folderInside: String,
    val isWanted: (String) -> Boolean = { true }
)
