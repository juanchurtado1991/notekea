package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.notekea
import app.notekea.autotest.scrollInNote
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder

private const val IMAGES_NOTE = "Images and files"
private const val IMAGES_FILE = "$PLAYGROUND/Editor/Images and files.md"
private const val IMAGES_SHOWN = "A picture at its own size"
private const val MENU_PDF = "Weekly menu.pdf"

private const val SCRIPT = "Kitchen timer.sh"

private const val OPEN_WITH_APP = "Open in the system’s app"

internal fun SuiteBuilder.attachmentSystemCases() {
    pdfOpens()
    locateMissing()
    attachFromMenu()
    unknownFileShows()
}

private fun SuiteBuilder.pdfOpens() {
    automated("1.8-03", "A PDF's card and a link to it open the PDF in a tab of Notekea, not with the system's app") {
        openPlaygroundNote(IMAGES_NOTE, IMAGES_SHOWN)

        cursorToNoteStart()
        scrollInNote(MENU_PDF)
        expectText("Opens in a tab")
        click(MENU_PDF)
        expectText(OPEN_WITH_APP)
        press(Mod + Key.W)
        expectNoText(OPEN_WITH_APP)
        clickWords("the menu")
        expectText(OPEN_WITH_APP)

        if (notekea().fileOpener.opened.isNotEmpty()) {
            throw CaseFailure("expected $MENU_PDF opened in a tab, it opened with its app")
        }
    }
}

private fun SuiteBuilder.locateMissing() {
    automated("1.8-04", "Locate… points a missing picture at the file chosen, copied into the attachments folder") {
        openPlaygroundNote(IMAGES_NOTE, IMAGES_SHOWN)
        notekea().attachmentPicker.nextPick = outside("Found plate.png")
        cursorToNoteStart()
        // Scrolled so the button is below the pinned toolbar, which would otherwise take the click.
        scrollNoteTo("Locate…")
        click("Locate…")
        expectFile(IMAGES_FILE, containing = "![[Found plate.png]]")
        expectFile("$PLAYGROUND/attachments/Found plate.png")
    }
}

private fun SuiteBuilder.attachFromMenu() {
    automated("1.8-05", "More › Image or file attaches the file chosen and embeds it on a line of its own") {
        openPlaygroundNote(IMAGES_NOTE, IMAGES_SHOWN)
        notekea().attachmentPicker.nextPick = outside("Shopping list.pdf")
        cursorToNoteStart()
        clickIcon("More")
        click("Image or file")
        expectFile(IMAGES_FILE, containing = "![[Shopping list.pdf]]")
        expectFile("$PLAYGROUND/attachments/Shopping list.pdf")
    }
}

private fun SuiteBuilder.unknownFileShows() {
    automated(
        "1.8-15",
        "A file of a type Notekea does not know shows in its folder, from its card and from a sentence, and never opens"
    ) {
        openPlaygroundNote(LINKS_OUT, LINKS_OUT_SHOWN)
        cursorToNoteStart()

        expectText("Shows in its folder")
        click(SCRIPT)
        expectShown(times = 1)
        clickWords("My invoice")
        expectShown(times = 2)

        if (notekea().fileOpener.opened.isNotEmpty()) {
            throw CaseFailure("expected $SCRIPT only shown in its folder, it was opened")
        }
    }
}

private fun CaseScope.expectShown(times: Int) {
    waitFor("expected $SCRIPT shown in its folder $times times, it was not") {
        notekea().fileRevealer.revealed.count { it.name == SCRIPT } == times
    }
}

private fun CaseScope.outside(name: String): String = file("Outside files/$name").toString()
