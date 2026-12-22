package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.expectOrderOnScreen
import app.notekea.autotest.waitForResult
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder

private const val THREE_LINES = "Buy corn flour\nBuy fresh cheese\nSoak the beans"

/** The cases of 1.17 about the toolbar's buttons and the shortcuts of formatting (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.formattingCases() {
    toolbarButtons()
    headingAndEmphasis()
    listButtons()
    noteLink()
    webLinkAndTags()
    formattingMoreCases()
}

private fun SuiteBuilder.toolbarButtons() {
    automated(
        "1.17-01",
        "The toolbar's buttons and More hold every format",
        window = WIDE_WINDOW
    ) {
        openFormatting()

        listOf(
            "Heading",
            "Bold",
            "Italic",
            "Link to a note",
            "Tag",
            "Checklist",
            "Bulleted list",
            "Insert template"
        ).forEach { expectLabel(it) }

        expectLabel("Source: the note as written")
        expectLabel("Find in note")
        clickIcon("More")

        listOf(
            "Strikethrough",
            "Highlight",
            "Inline code",
            "Web link",
            "Numbered list",
            "Callout",
            "Code block",
            "Query",
            "Image or file",
            "Add property",
            "Quote",
            "Divider",
            "Table"
        ).forEach { expectText(it) }

        press(Key.Escape)
    }
}

private fun SuiteBuilder.headingAndEmphasis() {
    automated(
        "1.17-02",
        "Heading, Bold and Italic format the line or the words, and undo themselves"
    ) {
        openFormatting()
        heading("Large heading")
        expectInNote("\n# Weekend arepas\n")
        heading("Large heading")
        expectInNote("\nWeekend arepas\n")
        heading("Medium heading")
        expectInNote("\n## Weekend arepas\n")
        select("corn flour")
        clickIcon("Bold")
        expectInNote("Buy **corn flour**")
        clickIcon("Bold")
        expectInNote("Buy corn flour")
        select("fresh")
        press(Mod + Key.I)
        expectInNote("Buy *fresh* cheese")
        cursorAt("Soak the bea")
        press(Mod + Key.B)
        expectInNote("Soak the **beans**")
        press(Mod + Key.B)
        expectInNote("Soak the beans")
        cursorAt("nothing below is Markdown yet.")
        clickIcon("Bold")
        expectSelected("bold text")
        type("soft")
        expectInNote("Markdown yet.**soft**")
        select("fresh")
        clickIcon("More")
        click("Highlight")
        expectInNote("==fresh==")
        expectFile(FORMATTING_FILE, containing = "## Weekend arepas")
    }
}

private fun SuiteBuilder.listButtons() {
    automated(
        "1.17-03",
        "The list buttons change every selected line and keep them selected",
        window = WIDE_WINDOW
    ) {
        openFormatting()
        select(THREE_LINES)
        clickIcon("Checklist")
        expectInNote("- [ ] Buy corn flour\n- [ ] Buy fresh cheese\n- [ ] Soak the beans")
        clickIcon("More")
        click("Numbered list")
        expectInNote("1. Buy corn flour\n2. Buy fresh cheese\n3. Soak the beans")
        clickIcon("Bulleted list")
        expectInNote("- Buy corn flour\n- Buy fresh cheese\n- Soak the beans")
        clickIcon("Checklist")
        expectInNote("- [ ] Buy corn flour\n- [ ] Buy fresh cheese\n- [ ] Soak the beans")

        val tasks = ui.onAllNodes(
            hasContentDescription(value = "Task") and hasStateDescription("not checked")
        )

        ui.waitUntil(timeoutMillis = 10_000) {
            tasks.fetchSemanticsNodes().size == 3
        }

        tasks
            .fetchSemanticsNodes()
            .withIndex()
            .maxBy { it.value.boundsInRoot.top }
            .index
            .let { tasks[it].clickWhenStill() }

        expectInNote("- [x] Soak the beans")
    }
}

private fun SuiteBuilder.noteLink() {
    automated(
        "1.17-04",
        "Link to a note links the selected words to the note picked"
    ) {
        openFormatting()
        select("coffee")
        clickIcon("Link to a note")
        expectText("Choose a note to link")
        type("cafe")
        waitForResult("Café con leche")
        press(Key.Enter)
        expectInNote("[[Café con leche|coffee]]")
        press(Mod + Key.K)
        expectText("Choose a note to link")
        press(Key.Escape)
        expectNoText("Choose a note to link")
        type(" hot")
        expectInNote("[[Café con leche|coffee]] hot")
        // In the cursor's block the words are the editor's text, not a link.
        cursorToNoteStart()
        clickWords("coffee")
        tab("Café con leche")
    }
}

private fun SuiteBuilder.webLinkAndTags() {
    automated("1.17-05", "Web link and Tag write a link and the vault's tags") {
        openFormatting()
        select("hot pan")
        press(Mod + Shift + Key.K)
        expectText("Address")
        type("example.com")
        press(Key.Enter)
        expectInNote("[hot pan](https://example.com)")
        cursorAt("Weekend arepas")
        clickIcon("Tag")
        expectText("Find or create a tag")

        expectOrderOnScreen(
            listOf("#recipe", "#journal", "#smoke", "#travel", "#crlf", "#editor")
        )

        pickTag(
            "rec",
            listOf("#recipe", "#recipe/drinks", "New tag: #rec")
        )

        expectInNote("Weekend arepas #recipe")

        pickTag("weekend", listOf("#weekend"))

        expectInNote("Weekend arepas #recipe #weekend")
        expectText("Saved")
        clickIcon("Tag")
        type("week")
        expectText("#weekend")
        press(Key.Escape)
        type("now")
        expectInNote("#weekend now")
    }
}

private fun CaseScope.heading(level: String) {
    cursorAt("Weekend are")
    clickIcon("Heading")
    click(level)
}

private fun CaseScope.pickTag(typed: String, expected: List<String>) {
    if (!isTagPickerOpen()) clickIcon("Tag")
    type(typed)
    expected.forEach { expectText(it) }
    press(Key.Enter)
}

private fun CaseScope.isTagPickerOpen(): Boolean = ui
    .onAllNodes(hasText("Find or create a tag"))
    .fetchSemanticsNodes()
    .isNotEmpty()

internal fun CaseScope.hasLabel(label: String): Boolean = ui
    .onAllNodes(hasContentDescription(label))
    .fetchSemanticsNodes()
    .isNotEmpty()

internal fun CaseScope.expectLabel(label: String) {
    ui.waitUntil(timeoutMillis = 10_000) { hasLabel(label) }
}
