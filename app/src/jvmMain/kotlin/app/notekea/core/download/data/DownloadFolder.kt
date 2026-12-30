package app.notekea.core.download.data

import app.notekea.core.download.domain.DownloadFile
import java.nio.file.Path

class DownloadFolder(val root: Path) {
    fun installed(file: DownloadFile): Path = root.resolve(file.fileName)

    fun partial(file: DownloadFile): Path = root.resolve(file.fileName + PARTIAL_SUFFIX)

    private companion object {
        const val PARTIAL_SUFFIX = ".part"
    }
}
