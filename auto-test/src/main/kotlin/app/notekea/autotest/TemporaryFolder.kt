package app.notekea.autotest

import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively

/** Deletes this folder when the process ends: the app started on it may still be writing until then. */
@OptIn(ExperimentalPathApi::class)
internal fun Path.deleteOnExit() {
    Runtime.getRuntime().addShutdownHook(
        Thread {
            // Git writes its objects read-only, which Windows refuses to delete.
            toFile().walkBottomUp().forEach { it.setWritable(true) }
            deleteRecursively()
        }
    )
}
