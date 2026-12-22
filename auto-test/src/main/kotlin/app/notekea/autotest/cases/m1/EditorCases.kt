package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import app.notekea.autotest.SmokeScenarios
import app.notekea.autotest.clickInTree
import app.notekea.autotest.openNote
import app.notekea.autotest.relaunch
import app.notekea.autotest.titleField
import app.notekea.autotest.typeAtEnd
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val SHARED = "Shared note"
private const val SHARED_TEXT = "Another app changes or deletes this note"
private const val SHARED_FILE = "$PLAYGROUND/Editor/Shared note.md"
private const val OUTSIDE_PAUSE_MILLIS = 1_500L

/** The cases of 1.5 that write and save notes (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.editorCases() {
    typingIsSaved()
    savedOnLeaving()
    windowsLineEndings()
    renameFromTitle()
    outsideEdit()
    conflictWhileTyping()
    deletedOutside()
}

private fun SuiteBuilder.typingIsSaved() {
    automated("1.5-01", "Typing is saved, the frontmatter as it was") {
        openPlaygroundNote("Arepas", AREPAS_FLOUR)

        typeAtEnd(AREPAS_FLOUR, "\nServe them warm.")

        expectText("Unsaved")
        expectText("Saved")

        expectFile("$PLAYGROUND/Recipes/Arepas.md", containing = "Serve them warm.")

        expectFile(
            "$PLAYGROUND/Recipes/Arepas.md",
            containing = "---\ntags: [recipe, venezuelan]\naliases: [Arepa, Corn cakes]\nservings: 6\n---\n"
        )
    }
}

private fun SuiteBuilder.savedOnLeaving() {
    automated("1.5-02", "Mod+S, leaving the note and quitting all save it") {
        openPlaygroundNote("Arepas", AREPAS_FLOUR)
        typeAtEnd(AREPAS_FLOUR, "\nFirst line.")
        press(Mod + Key.S)
        expectFile("$PLAYGROUND/Recipes/Arepas.md", containing = "First line.")
        typeAtEnd(AREPAS_FLOUR, "\nSecond line.")
        clickInTree(WELCOME)
        expectFile("$PLAYGROUND/Recipes/Arepas.md", containing = "Second line.")
        clickInTree("Arepas")
        typeAtEnd(AREPAS_FLOUR, "\nThird line.")
        relaunch()
        expectFile("$PLAYGROUND/Recipes/Arepas.md", containing = "Third line.")
    }
}

private fun SuiteBuilder.windowsLineEndings() {
    automated("1.5-03", "A note with Windows line endings keeps them") {
        openPlaygroundNote("Windows line endings", "Every line ends with CR LF.")

        typeAtEnd("Every line ends with CR LF.", "\nOne more line.")

        val note = "$PLAYGROUND/Editor/Windows line endings.md"

        expectFile(note, containing = "One more line.")

        val text = Files.readString(file(note))
        val lines = text.split("\n").dropLast(1)
        val header = "---\r\ntitle: Written on Windows\r\ntags: [crlf]\r\n---\r\n"

        val isChanged = lines.any { !it.endsWith("\r") } || !text.startsWith(header)

        if (isChanged) {
            throw CaseFailure(
                "expected every line to end with CR LF and the frontmatter unchanged"
            )
        }
    }
}

private fun SuiteBuilder.renameFromTitle() {
    automated("1.5-04", "Renaming a note from its title") {
        openPlaygroundNote("Arepas", AREPAS_FLOUR)

        renameFromTitle("Arepas", "Arepas reina")

        expectText("Links updated in 3 notes: 2026-10-20, Read mode, Welcome.")
        expectFile("$PLAYGROUND/Recipes/Arepas reina.md")

        renameFromTitle("Arepas reina", "a/b")

        expectText(
            "Enter a name that is not too long and has no characters like / : * ? or quotes."
        )

        press(Key.Escape)
        expectText("Arepas reina")
    }
}

private fun SuiteBuilder.outsideEdit() {
    automated("1.5-05", "A change made by another app shows at once") {
        openPlaygroundNote(SHARED, SHARED_TEXT)
        scenarios().editNote("10:00:00")
        expectText("Edited outside Notekea at 10:00:00.", true)
    }
}

private fun SuiteBuilder.conflictWhileTyping() {
    automated("1.5-06", "A change by another app while typing asks which to keep") {
        openPlaygroundNote(SHARED, SHARED_TEXT)
        typeAtEnd(SHARED_TEXT, "\nMine.")
        scenarios().editNote("10:00:00")
        expectText("This note changed outside Notekea while you were editing it.")
        click("Keep mine")
        expectFile(SHARED_FILE, containing = "Mine.")
        typeAtEnd(SHARED_TEXT, "\nMine again.")
        scenarios().editNote("11:00:00")
        expectText("This note changed outside Notekea while you were editing it.")
        click("Load theirs")
        expectText("Edited outside Notekea at 11:00:00.", true)
        expectNoText("Mine again.", true)
    }
}

private fun SuiteBuilder.deletedOutside() {
    automated("1.5-07", "A note deleted by another app can be restored or closed") {
        openPlaygroundNote(SHARED, SHARED_TEXT)
        scenarios().deleteNote()
        expectText("This note was moved or deleted outside Notekea.")
        click("Restore")
        expectFile(SHARED_FILE, containing = SHARED_TEXT)

        // Notekea looks at an open note once a second; a person takes longer than that before the next change.
        Thread.sleep(OUTSIDE_PAUSE_MILLIS)
        scenarios().deleteNote()
        expectText("This note was moved or deleted outside Notekea.")
        click("Close")
        expectNoText(SHARED)
    }
}

/** Opens the Playground Vault and its note [name] with the quick switcher. */
internal fun CaseScope.openPlaygroundNote(name: String, shownText: String) {
    openPlayground()
    openNote(name, shownText)
}

private fun CaseScope.renameFromTitle(name: String, newName: String) {
    titleField(name = name).apply {
        clickWhenStill()
        performTextReplacement(newName)
    }

    // The field is drawn anew with the new text, so it is found again to confirm it.
    titleField(name = newName).performKeyInput { pressKey(Key.Enter) }
}

private fun CaseScope.scenarios() = SmokeScenarios(folders.data, folders.data)
