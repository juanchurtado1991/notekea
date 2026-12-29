package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.performTextClearance
import app.notekea.autotest.openSwitcher
import app.notekea.autotest.waitForResult
import com.testbuddy.SuiteBuilder

fun SuiteBuilder.quickSwitcherCases() {
    openByPartOfName()
    aliasesAndAccents()
    folderPath()
}

private fun SuiteBuilder.openByPartOfName() {
    automated("1.6-01", "The quick switcher opens a note by part of its name") {
        openPersonalNotes()
        openSwitcher()
        type("are")
        waitForResult("Arepas")
        press(Key.Enter)
        expectText("2 cups pre-cooked white corn flour", true)
    }
}

private fun SuiteBuilder.aliasesAndAccents() {
    automated("1.6-02", "The quick switcher finds aliases and names with accents") {
        openPersonalNotes()
        openSwitcher()
        type("corn cakes")
        waitForResult("Arepas")
        expectText("Corn cakes")
        ui.onNode(isFocused() and hasSetTextAction()).performTextClearance()
        type("cafe")
        waitForResult("Café con leche")
    }
}

private fun SuiteBuilder.folderPath() {
    automated("1.6-03", "The quick switcher matches a folder path") {
        openPersonalNotes()
        openSwitcher()
        type("gard/tom")
        waitForResult("Tomato plan")
        expectText("Projects/Garden/Tomato plan")
    }
}
