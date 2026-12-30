package app.notekea.autotest

import app.notekea.core.platform.data.BundledFolder
import java.nio.file.Path

object BundledSmokeData {
    private val bundled = BundledFolder("/smoke-data/")

    fun extract(target: Path): Path {
        bundled.copyTo(target)
        return target
    }
}
