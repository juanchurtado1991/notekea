package com.testbuddy.app

import java.nio.file.Files
import java.nio.file.Path

public class AutoTestFolders(public val root: Path) {
    public val data: Path = root.resolve("Test data")
    public val report: Path = root.resolve("Report")
    internal val work: Path = root.resolve(".auto-test")

    public fun create(): AutoTestFolders = apply {
        listOf(data, report, work).forEach { Files.createDirectories(it) }
    }

    public companion object {
        public fun default(appName: String): AutoTestFolders {
            val home = Path.of(System.getProperty("user.home"))
            val documents = home.resolve("Documents")
            val parent = if (Files.isDirectory(documents)) documents else home
            return AutoTestFolders(parent.resolve("$appName QA"))
        }
    }
}
