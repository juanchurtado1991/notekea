package com.testbuddy

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.deleteRecursively

@OptIn(ExperimentalPathApi::class)
internal class CaseWorkspace(private val workFolder: Path, private val dataSources: List<Path>) {
    fun prepare(caseId: String): CaseFolders {
        val root = caseRoot(caseId)
        root.deleteRecursively()

        val folders = CaseFolders(
            Files.createDirectories(root.resolve(APP_DATA)),
            Files.createDirectories(root.resolve(DATA))
        )

        dataSources.forEach {
            it.copyToRecursively(
                folders.data,
                followLinks = false,
                copyAction = copyKeepingTimes()
            )
        }

        return folders
    }

    /** An app may still be closing its database, so what cannot be deleted now is deleted at process exit. */
    fun clean(caseId: String) {
        val root = caseRoot(caseId)

        val isDeleted = runCatching { root.deleteRecursively() }.isSuccess

        if (!isDeleted) {
            Runtime.getRuntime().addShutdownHook(
                Thread {
                    runCatching { root.deleteRecursively() }
                }
            )
        }
    }

    fun screenshotFile(caseId: String): Path = Files
        .createDirectories(workFolder.resolve(SCREENSHOTS))
        .resolve("${fileName(caseId)}.png")

    private fun caseRoot(caseId: String): Path = workFolder
        .resolve(CASES)
        .resolve(fileName(caseId))

    private fun fileName(caseId: String): String = caseId.replace(Regex("[^A-Za-z0-9._-]"), "_")

    private companion object {
        const val CASES = "cases"
        const val APP_DATA = "app-data"
        const val DATA = "data"
        const val SCREENSHOTS = "screenshots"
    }
}
