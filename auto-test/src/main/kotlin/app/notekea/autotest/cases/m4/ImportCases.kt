package app.notekea.autotest.cases.m4

import app.notekea.autotest.expectFolder
import app.notekea.autotest.notekea
import com.testbuddy.CaseScope
import com.testbuddy.SuiteBuilder
import java.io.File
import kotlin.time.Duration.Companion.minutes

private const val REMOTE = "import-remote.git"
private const val SEED = "import-seed"
private const val NOTE_NAME = "From the repository"
private val IMPORT_TIMEOUT = 3.minutes

/**
 * Import a vault from a repository, on the welcome screen: a repository on disk made by the case (`file://`), so no
 * account or network is needed. What is no address is said under the address; the real one brings the notes into a new
 * folder, which opens as the vault, already syncing.
 */
internal fun SuiteBuilder.importCases() {
    automated(
        "1.3-11",
        "Import from a repository says a bad address, then brings the notes into a new folder and opens it",
        IMPORT_TIMEOUT
    ) {
        val remote = seededRemote()

        // The folder goes into the case's data, never into the person's Documents.
        notekea().folderPicker.nextPick = file("").toString()

        click("Import from a repository…")
        expectText("Import a vault from a repository")
        click("Change…")
        click("Import")

        expectText(
            "That is not the address of a repository Notekea can reach",
            true
        )

        click("https://github.com/you/notes.git")
        type(remote.toURI().toString())
        expectText("import-remote")
        click("Import")

        expectText(NOTE_NAME)
        expectFile("import-remote/$NOTE_NAME.md")
        expectFolder("import-remote/.git")
    }
}

/** A bare repository in the case's data folder that holds one note, pushed from a clone of it. */
private fun CaseScope.seededRemote(): File = bareRemote(REMOTE).also {
    pushFromClone(it, SEED, "$NOTE_NAME.md", "# $NOTE_NAME\n\nWritten on another computer.\n", "first note")
}
