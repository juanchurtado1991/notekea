package app.notekea.autotest

import app.notekea.core.data.BundledFolder
import java.nio.file.Path

/**
 * The smoke data the build bundles into the Auto-Test (`smoke-data/` of the repository: the vaults and the files the
 * scenarios copy), written out to a folder.
 */
object BundledSmokeData {
    private val bundled = BundledFolder("/smoke-data/")

    fun extract(target: Path): Path {
        bundled.copyTo(target)
        return target
    }
}
