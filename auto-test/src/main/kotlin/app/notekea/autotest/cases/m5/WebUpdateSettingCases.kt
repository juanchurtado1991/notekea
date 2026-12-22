package app.notekea.autotest.cases.m5

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.StandInDocsSite
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.relaunch
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val NOTE = "$PLAYGROUND/web sources/Page 4.md"
private const val ASK_PAGES = "Ask before reading web pages"

/**
 * Settings → General, Web sources (the developer's requests of 2026-11-13 and 2026-11-14): chosen every week, a
 * clipped note whose page changed is rewritten on its own the next time the vault opens, with no dialog; Update now
 * does it at once. And Settings → Chat memory's switch to ask before the chat reads web pages (2026-12-07).
 */
internal fun SuiteBuilder.webUpdateSettingCases() {
    automated(
        "5.2-06",
        "Update web sources every week, in Settings, updates a clipped note when the vault opens again"
    ) {
        val page = StandInDocsSite.ADDRESS.replace("intro", "page-4")

        Files.createDirectories(file("$PLAYGROUND/web sources"))

        Files.writeString(
            file(NOTE),
            "---\nsource: \"$page\"\nclipped: 2026-10-01\n---\n\n# Page 4\n\n## Original text\n\nAs it was.\n"
        )

        openPlayground()

        pressInWindow(Mod + Key.Comma)
        expectText("Update on their own")
        click("Never")
        click("Every week")
        press(Key.Escape)
        relaunch()

        expectFile(NOTE, containing = "Page 4 explains one part of the guide")

        expectNoText("Reading page")
    }

    automated(
        "5.2-07",
        "Update now, in Settings, updates the web sources at once and says when they were last updated"
    ) {
        val page = StandInDocsSite.ADDRESS.replace("intro", "page-4")

        Files.createDirectories(file("$PLAYGROUND/web sources"))

        Files.writeString(
            file(NOTE),
            "---\nsource: \"$page\"\nclipped: 2026-10-01\n---\n\n# Page 4\n\n## Original text\n\nAs it was.\n"
        )

        openPlayground()

        pressInWindow(Mod + Key.Comma)
        expectText("Web sources")
        expectText("Never")
        click("Update now")

        expectFile(NOTE, containing = "Page 4 explains one part of the guide")

        expectText("Today")
    }

    automated(
        "5.2-09",
        "Ask before reading web pages, in Settings → Chat memory, is off, and stays on once turned on"
    ) {
        openPlayground()
        pressInWindow(Mod + Key.Comma)
        click("Chat memory")
        expectSwitchOff(ASK_PAGES)
        clickIcon(ASK_PAGES)
        expectSwitchOn(ASK_PAGES)
        relaunch()
        pressInWindow(Mod + Key.Comma)
        click("Chat memory")
        expectSwitchOn(ASK_PAGES)
        // Off again: a QA run keeps its settings, and the next run starts from off.
        clickIcon(ASK_PAGES)
        expectSwitchOff(ASK_PAGES)
    }
}
