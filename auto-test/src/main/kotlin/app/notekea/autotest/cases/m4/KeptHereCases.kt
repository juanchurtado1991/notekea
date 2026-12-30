package app.notekea.autotest.cases.m4

import app.notekea.autotest.cases.m1.PLAYGROUND
import com.testbuddy.SuiteBuilder
import java.nio.file.Files
import kotlin.time.Duration.Companion.minutes

private const val DIARY = "Diary.md"
private const val RULES = ".gitignore"
private const val LATER = "Later.md"

internal fun SuiteBuilder.keptHereCases() {
    automated(
        "4.2-12",
        "A note .gitignore kept out stays on this computer when another device changes that file",
        2.minutes
    ) {
        val remote = bareRemote()
        Files.writeString(file("$PLAYGROUND/$RULES"), "$DIARY\n")
        Files.writeString(file("$PLAYGROUND/$DIARY"), "# Diary\n")
        connect(remote)
        expectInRemote(remote, RULES) { it != null }

        pushFromClone(remote, "Other computer", RULES, "Drafts/\n", "other rules")
        click("Sync now")

        expectText("Files that stay on this computer")
        click("Keep here")
        clickIcon("Close")

        Files.writeString(file("$PLAYGROUND/$LATER"), "# Later\n")
        expectInRemote(remote, LATER) { it != null }
        expectInRemote(remote, DIARY) { it == null }
        expectFile("$PLAYGROUND/$DIARY")
    }
}
