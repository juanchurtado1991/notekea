package app.notekea.core.download.data

import app.notekea.core.download.domain.DownloadFile

class ArchivedProgram(
    val archive: DownloadFile,
    val version: String,
    val program: String,
    val folderInside: String,
    val isWanted: (String) -> Boolean = { true }
)
