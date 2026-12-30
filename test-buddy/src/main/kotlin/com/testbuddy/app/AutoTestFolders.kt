package com.testbuddy.app

import java.nio.file.Files
import java.nio.file.Path

/** What was answered and reported is kept by [version]: a new one starts clean, and no report mixes two. */
public class AutoTestFolders(public val root: Path, version: String) {
    public val data: Path = root.resolve("Test data")
    public val report: Path = root.resolve("Report").resolve(version)
    internal val work: Path = root.resolve(".auto-test").resolve(version)

    public fun create(): AutoTestFolders = apply {
        listOf(data, report, work).forEach { Files.createDirectories(it) }
    }

    public companion object {
        public fun default(appName: String, version: String): AutoTestFolders {
            val home = Path.of(System.getProperty("user.home"))
            val documents = home.resolve("Documents")
            val parent = if (Files.isDirectory(documents)) documents else home
            return AutoTestFolders(parent.resolve("$appName QA"), version)
        }
    }
}
