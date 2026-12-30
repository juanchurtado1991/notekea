package app.notekea.autotest.cases.m4

import app.notekea.autotest.cases.m1.PLAYGROUND
import com.testbuddy.SuiteBuilder
import java.nio.file.Files
import kotlin.time.Duration.Companion.minutes

private val TRIPS = listOf("Trips/Lima.md", "Trips/Rome.md")

internal fun SuiteBuilder.missingFilesCases() {
    automated(
        "4.2-10",
        "Notes gone without the app stop the sync with a question, and Bring them back puts them where they were",
        2.minutes
    ) {
        val remote = bareRemote()
        Files.createDirectories(file("$PLAYGROUND/Trips"))
        TRIPS.forEach { Files.writeString(file("$PLAYGROUND/$it"), "# $it\n") }
        connect(remote)
        TRIPS.forEach { note -> expectInRemote(remote, note) { it != null } }

        TRIPS.forEach { Files.delete(file("$PLAYGROUND/$it")) }
        click("Sync now")
        clickIcon("Close")

        expectText("Sync is waiting for you")
        expectText("2 files are no longer in this vault’s folder. Nothing syncs until you say what to do.")
        TRIPS.forEach { note -> expectInRemote(remote, note) { it != null } }

        click("Review")
        expectText("2 files are missing")
        click("Bring them back")

        TRIPS.forEach { expectFile("$PLAYGROUND/$it") }
        expectText("Up to date")
        expectNoText("Sync is waiting for you")
    }
}
