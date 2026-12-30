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

internal fun SuiteBuilder.importCases() {
    automated(
        "1.3-11",
        "Import from a repository says a bad address, then brings the notes into a new folder and opens it",
        IMPORT_TIMEOUT
    ) {
        val remote = seededRemote()

        notekea().folderPicker.nextPick = file("").toString()

        click("Import from a repository…")
        expectText("Import a vault from a repository")
        click("Change…")
        click("Import")

        expectText("That is not the address of a repository Notekea can reach", true)

        click("https://github.com/you/notes.git")
        type(remote.toURI().toString())
        expectText("import-remote")
        click("Import")

        expectText(NOTE_NAME)
        expectFile("import-remote/$NOTE_NAME.md")
        expectFolder("import-remote/.git")
    }
}

private fun CaseScope.seededRemote(): File = bareRemote(REMOTE).also {
    pushFromClone(it, SEED, "$NOTE_NAME.md", "# $NOTE_NAME\n\nWritten on another computer.\n", "first note")
}
