package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import app.notekea.autotest.clickInTree
import app.notekea.autotest.expectNoResult
import app.notekea.autotest.expectSidePanel
import app.notekea.autotest.noteText
import app.notekea.autotest.openNote
import app.notekea.autotest.openVault
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.relaunch
import app.notekea.autotest.rightClickInTree
import app.notekea.autotest.treeRow
import app.notekea.autotest.waitForResult
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder
import com.testbuddy.WindowSize
import java.nio.file.Files
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private const val TEMPLATES_VAULT = "Templates Vault"
private const val KICKOFF = "Kickoff notes"
private const val KICKOFF_FILE = "$TEMPLATES_VAULT/Projects/Kickoff notes.md"
private const val KICKOFF_TEXT = "Goals for the launch."
private const val WELCOME_TEXT = "This is a sample vault"
private const val PANEL_WIDTH_SLACK = 20f
private const val WIDE_WIDTH = 1700
private const val WIDE_HEIGHT = 900

/** The cases of 1.12, templates, and the panels' first width (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.templateCases() {
    firstTemplate()
    templatesFromSettings()
    emptyNoteBecomesTemplate()
    newNoteFromTemplate()
    templateForFolder()
    templateReplacesSelection()
    templatesInObsidian()
    panelsFirstWidth()
}

private fun SuiteBuilder.firstTemplate() {
    automated("1.12-01", "Without templates, Create makes an example and inserts it") {
        openPlayground()

        clickInTree(WELCOME)
        cursorAtEnd(WELCOME_TEXT)
        press(Mod + Key.T)
        expectText("No templates folder yet")

        expectText(
            "Create a templates folder to add templates. It starts with an example you can change."
        )

        click("Create")
        expectFile("$PLAYGROUND/templates/Meeting notes.md")
        waitForResult("Meeting notes")
        click("Meeting notes")
        val welcome = "$PLAYGROUND/Welcome.md"

        expectFile(welcome, containing = "Date: ${LocalDate.now()} at ")

        listOf("## Attendees", "## Action items", "tags: meeting").forEach {
            expectFile(welcome, containing = it)
        }
    }
}

private fun SuiteBuilder.templatesFromSettings() {
    automated(
        "1.12-02",
        "Obsidian's template settings decide the folder and the formats"
    ) {
        openVault(TEMPLATES_VAULT, "Projects")

        openNote(KICKOFF, KICKOFF_TEXT)

        cursorAtEnd(KICKOFF_TEXT)
        press(Mod + Key.T)
        expectText("Find a template to insert")
        waitForResult("Meeting")
        waitForResult("Work/Weekly review")
        type("wee")
        // Related (2.4) may show the Meeting snippet as a card: only the picker must let it go.
        expectNoResult("Meeting")
        clearText()
        waitForResult("Meeting")
        press(Key.Enter)
        val today = LocalDate.now()

        val date = today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " (" +
            today.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)) + ")"

        expectFile(KICKOFF_FILE, containing = "Date: $date at ")

        val text = Files.readString(file(KICKOFF_FILE))
        val isTwelveHour = Regex(pattern = """at \d{1,2}:\d{2} (AM|PM)""").containsMatchIn(text)

        val hasProperties = listOf("project", "meeting", "status: active", "type: meeting").all {
            it in text.substringBefore("# ")
        }

        if (!isTwelveHour || !hasProperties) {
            throw CaseFailure("expected h:mm AM or PM and the merged properties")
        }
    }
}

private fun SuiteBuilder.emptyNoteBecomesTemplate() {
    // A wide window, so the toolbar has room for Insert template outside More.
    automated(
        "1.12-03",
        "Insert template in the toolbar fills an empty note with the template",
        window = WindowSize(WIDE_WIDTH, WIDE_HEIGHT)
    ) {
        openVault(TEMPLATES_VAULT, "Projects")

        openNote("Empty note", "Empty note")

        clickIcon("Insert template")
        waitForResult("Meeting")
        press(Key.Enter)
        val note = "$TEMPLATES_VAULT/Projects/Empty note.md"

        listOf("meeting", "type: meeting", "# Empty note", "## Attendees").forEach {
            expectFile(note, containing = it)
        }
    }
}

private fun SuiteBuilder.newNoteFromTemplate() {
    automated("1.12-04", "New note from template makes a named note from it") {
        openVault(TEMPLATES_VAULT, "Projects")

        rightClickInTree("Projects")
        click("New note from template")
        expectText("Choose a template for the new note")
        waitForResult("Meeting")
        press(Key.Enter)
        expectFile("$TEMPLATES_VAULT/Projects/Untitled.md")
        waitForNameField("Untitled")
        clearText()
        type("Team sync")
        press(Key.Enter)
        val note = "$TEMPLATES_VAULT/Projects/Team sync.md"

        expectFile(note, containing = "# Team sync")

        expectFile(
            note,
            containing = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        )
    }
}

private fun SuiteBuilder.templateForFolder() {
    automated("1.12-05", "Mod+T on a folder makes a new note there from a template") {
        openVault(TEMPLATES_VAULT, "Projects")
        clickInTree("Projects")
        pressInWindow(Mod + Key.T)
        type("weekly")
        waitForResult("Work/Weekly review")
        press(Key.Enter)
        waitForNameField("Untitled")
        press(Key.Escape)
        val week = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH))
        expectFile("$TEMPLATES_VAULT/Projects/Untitled.md", containing = "## Week of $week")
        expectFile("$TEMPLATES_VAULT/Projects/Untitled.md", containing = "- Next:")
    }
}

private fun SuiteBuilder.templateReplacesSelection() {
    automated(
        "1.12-06",
        "A template replaces the selection, and one undo takes it back"
    ) {
        openVault(TEMPLATES_VAULT, "Projects")

        openNote(KICKOFF, KICKOFF_TEXT)

        pressInWindow(Mod + Key.T)
        expectText("Find a template to insert")
        press(Key.Escape)
        val field = noteText(KICKOFF_TEXT)

        val start = field
            .fetchSemanticsNode()
            .config[SemanticsProperties.EditableText]
            .text
            .indexOf("Goals")

        field.performTextInputSelection(
            TextRange(
                start,
                start + "Goals".length
            )
        )

        press(Mod + Key.T)
        type("weekly")
        waitForResult("Work/Weekly review")
        press(Key.Enter)

        expectFile(KICKOFF_FILE, containing = "- Next:")

        expectNoText("Goals for", true)

        press(Mod + Key.Z)

        expectFile(KICKOFF_FILE, containing = KICKOFF_TEXT)
    }
}

private fun SuiteBuilder.templatesInObsidian() {
    manual("1.12-07", ManualReason.SYSTEM) {
        prepare(TEMPLATES_VAULT)
        title("Obsidian muestra las mismas plantillas")

        steps(
            "Si Obsidian no está instalado, pulsa Saltar este caso.\n1. Abre la Templates " +
                "Vault desde la carpeta Test data en Obsidian y activa el plugin principal " +
                "Templates.\n2. Abre Projects › Kickoff notes y ejecuta \"Templates: Insert " +
                "template\"."
        )

        expected(
            "Obsidian muestra las mismas plantillas de Snippets y completa la fecha y la " +
                "hora con los mismos formatos que Notekea."
        )
    }
}

private fun SuiteBuilder.panelsFirstWidth() {
    automated(
        "1.12-08",
        "On a first launch the sidebar and the side panel are as wide"
    ) {
        openPlaygroundNote("Outline practice", "Arepas guide")
        expectSameWidths()
        relaunch()
        expectSameWidths()
    }
}

/** Waits until the tree's name field of a new entry, showing [name], has the keyboard. */
private fun CaseScope.waitForNameField(name: String) {
    ui.waitUntil(timeoutMillis = 10_000) {
        ui
            .onAllNodes(isFocused() and hasSetTextAction() and hasText(name))
            .fetchSemanticsNodes()
            .isNotEmpty()
    }
}

/** The sidebar and the side panel are as wide: a row of the tree spans one, the chat's title starts the other. */
private fun CaseScope.expectSameWidths() {
    expectSidePanel()

    val tree = treeRow(WELCOME).fetchSemanticsNode().boundsInRoot.width
    val window = ui
        .onAllNodes(isRoot())
        .onFirst()
        .fetchSemanticsNode()
        .size.width

    val title = ui
        .onAllNodes(matcher = hasText("Chat"))
        .fetchSemanticsNodes()
        .maxOf { it.boundsInRoot.left }

    val panel = window - title

    if (abs(tree - panel) > PANEL_WIDTH_SLACK) {
        throw CaseFailure("expected the panels as wide, $tree and $panel")
    }
}
