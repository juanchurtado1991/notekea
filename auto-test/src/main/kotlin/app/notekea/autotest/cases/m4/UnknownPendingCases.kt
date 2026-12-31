package app.notekea.autotest.cases.m4

import androidx.compose.ui.test.hasText
import app.notekea.autotest.cases.m1.PLAYGROUND
import com.testbuddy.CaseScope
import com.testbuddy.SuiteBuilder
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.time.Duration.Companion.minutes

private const val INDEX = "$PLAYGROUND/.git/index"
private const val KEPT_INDEX = "Index before"
private const val DAMAGED = "damaged"
private const val LATER = "Later.md"
private const val UP_TO_DATE = "Up to date"
private const val UNKNOWN = "Could not check what is pending"
private const val UNKNOWN_WAIT_MILLIS = 40_000L

internal fun SuiteBuilder.unknownPendingCases() {
    automated("4.2-13", "A vault whose Git files cannot be read is never said to be up to date", 2.minutes) {
        val remote = bareRemote()
        connect(remote)
        expectText(UP_TO_DATE)
        Files.copy(file(INDEX), file(KEPT_INDEX), StandardCopyOption.REPLACE_EXISTING)

        Files.writeString(file("$PLAYGROUND/$LATER"), "# Later\n")
        Files.writeString(file(INDEX), DAMAGED)
        clickIcon("Sync by itself")
        expectUnknown()
        expectNoText(UP_TO_DATE)

        Files.copy(file(KEPT_INDEX), file(INDEX), StandardCopyOption.REPLACE_EXISTING)
        click("Sync now")
        expectText(UP_TO_DATE)
        expectInRemote(remote, LATER) { it != null }
    }
}

// Looked at twice, ten seconds apart, before it is told.
private fun CaseScope.expectUnknown() {
    step("Expect “$UNKNOWN”")

    waitFor("expected to see \"$UNKNOWN\", it did not appear", UNKNOWN_WAIT_MILLIS) {
        ui.onAllNodes(hasText(UNKNOWN)).fetchSemanticsNodes().isNotEmpty()
    }
}
