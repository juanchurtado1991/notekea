package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.SmokeScenarios
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.noteText
import app.notekea.autotest.openNote
import app.notekea.autotest.openVault
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.waitForResult
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder

private const val FIND_NOTE = "Find a note by name or alias"
private const val SEARCH_TEXT = "Search the text of your notes"

/** The cases of 1.6 that search inside the notes and drive the palette (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.searchCases() {
    contentSearch()
    tagSearch()
    paletteKeyboard()
    tagLink()
    emptyResults()
    outsideEditFound()
    largeVaultSearch()
    typingAfterThePalette()
    railSearchButton()
}

private fun SuiteBuilder.contentSearch() {
    automated("1.6-04", "Searching the notes' text lists matches as plain lines") {
        openPersonalNotes()
        pressInWindow(Mod + Shift + Key.F)
        expectText(SEARCH_TEXT)
        type("tomato")
        expectText("Planted the last tomato seedlings", true)
        listOf("2026-10-20", "Pasta e fagioli", "Tomato plan").forEach { expectText(it) }
        expectNoText("[[Tomato plan", true)
    }
}

private fun SuiteBuilder.tagSearch() {
    automated("1.6-05", "Searching a tag finds the notes that have it") {
        openPersonalNotes()
        pressInWindow(Mod + Shift + Key.F)
        type("#recipe")
        listOf("Arepas", "Café con leche", "Pasta e fagioli").forEach { waitForResult(it) }
        expectText("#recipe/drinks", true)
        expectNoText("Tomato plan")
    }
}

private fun SuiteBuilder.paletteKeyboard() {
    automated("1.6-06", "Tab switches the palette's search, Esc closes it") {
        openPersonalNotes()
        pressInWindow(Mod + Key.P)
        type("a")
        press(Key.Tab)
        expectText("a")
        press(Key.Tab)
        expectText("a")
        repeat(3) { press(Key.DirectionDown) }
        repeat(4) { press(Key.DirectionUp) }
        press(Key.Escape)
        expectNoText("a")
        expectText(WELCOME)
    }
}

private fun SuiteBuilder.tagLink() {
    automated("1.6-07", "A tag in a note opens the search for it") {
        openPersonalNotes()
        openNote("2026-10-21", "#travel")

        // In the cursor's block the words are the editor's text, not a link.
        cursorToNoteStart()
        expectText("#travel", true)
        clickWords("#travel")
        waitForResult("Lisbon trip")
        expectText("#journal #travel", true)
    }
}

private fun SuiteBuilder.emptyResults() {
    automated("1.6-08", "No match, and an empty Content search, explain themselves") {
        openPersonalNotes()
        pressInWindow(Mod + Key.P)
        type("zzz")
        expectText("No notes match")
        expectText("Try fewer letters, or press Tab to search inside notes.")
        press(Key.Tab)
        clearText()
        expectText("Search inside your notes")
        expectText("Type words or a #tag.")
    }
}

private fun SuiteBuilder.outsideEditFound() {
    automated("1.6-09", "A note changed by another app is found by its new text") {
        openPlayground()
        SmokeScenarios(smokeData = folders.data, scratch = folders.data).editNote("10:00:00")
        pressInWindow(Mod + Shift + Key.F)
        type("edited outside")
        waitForResult("Shared note")
        expectText("Edited outside Notekea at 10:00:00", true)
    }
}

private fun SuiteBuilder.largeVaultSearch() {
    automated("1.6-10", "Searching the large vault by name and by text") {
        openVault("Ghost Serializer", "ghost-compiler", false)
        pressInWindow(Mod + Key.P)
        type("flatreader")
        waitForResult("GhostJsonFlatReader")
        press(Key.Escape)
        pressInWindow(Mod + Shift + Key.F)
        type("perfect hash")
        waitForResult("PerfectHashFinder")
    }
}

private fun SuiteBuilder.typingAfterThePalette() {
    automated("1.6-11", "After the palette, typing goes on in the note") {
        openPlaygroundNote("Arepas", AREPAS_FLOUR)
        noteText(AREPAS_FLOUR).clickWhenStill()
        press(Mod + Key.P)
        press(Key.Escape)
        type("First")
        press(Mod + Key.P)
        type("pasta")
        waitForResult("Pasta e fagioli")
        press(Key.Enter)
        expectText("Pasta e fagioli")
        type("Second")
        expectFile("$PLAYGROUND/Recipes/Arepas.md", containing = "First")
        expectFile("$PLAYGROUND/Recipes/Pasta e fagioli.md", containing = "Second")
    }
}

private fun SuiteBuilder.railSearchButton() {
    automated("1.6-12", "The tool rail's magnifier opens the palette") {
        openPersonalNotes()
        openPaletteFromRail()
        press(Mod + Key.Backslash)
        openPaletteFromRail()
    }
}

private fun CaseScope.openPaletteFromRail() {
    clickIcon("Search notes")
    expectText(FIND_NOTE)
    press(Key.Escape)
    expectNoText(FIND_NOTE)
}
