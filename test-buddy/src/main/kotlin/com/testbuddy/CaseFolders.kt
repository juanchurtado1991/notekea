package com.testbuddy

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively

public class CaseFolders internal constructor(
    public val appData: Path,
    public val data: Path,
    private val sources: List<Path>
) {
    private val brought = mutableSetOf<String>()

    /** What the suite has under the first name of [path] is copied the first time it is asked for, and never again. */
    public fun resolve(path: String): Path {
        val resolved = data.resolve(path).normalize()
        require(resolved.startsWith(data)) { "\"$path\" is outside the case's data folder" }
        if (resolved != data) bring(data.relativize(resolved).first().toString())
        return resolved
    }

    @OptIn(ExperimentalPathApi::class)
    @Synchronized
    private fun bring(name: String) {
        if (!brought.add(name)) return

        sources.map { it.resolve(name) }.filter { Files.exists(it) }.forEach {
            it.copyToRecursively(data.resolve(name), followLinks = false, copyAction = copyKeepingTimes())
        }
    }
}
