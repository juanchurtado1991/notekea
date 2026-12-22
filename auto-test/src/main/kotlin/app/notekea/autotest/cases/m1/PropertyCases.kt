package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTextReplacement
import app.notekea.autotest.noteText
import app.notekea.autotest.openNote
import app.notekea.autotest.relaunch
import com.testbuddy.CaseScope
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val PRACTICE = "Properties practice"
private const val PRACTICE_TEXT = "Edit the properties above"
private const val PRACTICE_FILE = "$PLAYGROUND/Editor/Properties practice.md"
private const val BROKEN_FILE = "$PLAYGROUND/Editor/Broken properties.md"
private const val BROKEN_LINE = "this line is not a property"
private const val WELCOME_FILE = "$PLAYGROUND/Welcome.md"
private const val REMOVE_PROPERTY = "Remove property"
private const val ADD_PROPERTY = "Add property"

/** The cases of 1.14 about a note's properties (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.propertyCases() {
    propertiesShown()
    propertiesEdited()
    propertiesAddedAndRenamed()
    firstProperty()
    propertiesSource()
    brokenProperties()
    propertiesOfEachNote()
}

private fun SuiteBuilder.propertiesShown() {
    automated(
        "1.14-01",
        "The properties show as chips under the title, and opening never writes"
    ) {
        openPractice()
        val original = Files.readString(file(PRACTICE_FILE))

        listOf("status", "draft", "rating", "4", "done", "Nov 2, 2026").forEach {
            expectText(it)
        }

        listOf("#recipe", "#weekend", "Practice", "Form test", "book: Abuela's notebook").forEach {
            expectText(it, true)
        }

        relaunch()

        expectText(PRACTICE_TEXT, true)
        expectText("draft")

        expectFileStays(PRACTICE_FILE, original)
    }
}

private fun SuiteBuilder.propertiesEdited() {
    automated(
        "1.14-02",
        "Each property edited in the form is saved at once, only its lines"
    ) {
        openPractice()

        chooseNewStatus("draft", "ready")

        expectFile(PRACTICE_FILE, containing = "status: ready\n")

        openProperty("rating")
        editField("4", "five")

        expectFileStays(
            PRACTICE_FILE,
            Files.readString(file(PRACTICE_FILE))
        )

        editField("five", "5")

        expectFile(PRACTICE_FILE, containing = "rating: 5\n")
        closeProperty()

        clickIcon("done")

        expectFile(PRACTICE_FILE, containing = "done: true\n")

        openProperty("due")
        editField("Nov 2, 2026", "2026-11-09")

        expectFile(PRACTICE_FILE, containing = "due: 2026-11-09\n")
        closeProperty()

        expectText("Nov 9, 2026")

        openProperty("tags")
        addToList("tags", "brunch")

        expectFile(PRACTICE_FILE, containing = "  - brunch\n")
        closeProperty()

        openProperty("aliases")
        clickOnRowOf("Practice", "Remove")

        addToList("aliases", "Notekea")

        expectFile(PRACTICE_FILE, containing = "aliases: ['Form test', Notekea]\n")
        closeProperty()

        expectFile(PRACTICE_FILE, containing = "  book: Abuela's notebook\n  page: 12\n")
    }
}

private fun SuiteBuilder.propertiesAddedAndRenamed() {
    automated(
        "1.14-03",
        "A property is added, renamed (never to a taken or broken name) and removed"
    ) {
        openPractice()
        click(ADD_PROPERTY)
        click("Creation date")
        expectFile(PRACTICE_FILE, containing = "\ncreated: ")
        openProperty("created")
        editField("created", "favorite")
        expectFile(PRACTICE_FILE, containing = "\nfavorite: ")
        openProperty("favorite")
        editField("favorite", "status")
        editField("status", "bad: name")
        expectFile(PRACTICE_FILE, containing = "\nfavorite: ")
        expectFile(PRACTICE_FILE, containing = "status: draft\n")
        closeProperty()
        openProperty("rating")
        clickOnRowOf("rating", REMOVE_PROPERTY)
        expectNoText("rating")
        expectFile(PRACTICE_FILE, containing = "done: false\n")
    }
}

private fun SuiteBuilder.firstProperty() {
    automated(
        "1.14-04",
        "The first property adds a frontmatter, and removing the last removes it"
    ) {
        openPlaygroundNote(WELCOME, "This is a sample vault")

        expectNoText(ADD_PROPERTY)
        clickIcon("More")
        click(ADD_PROPERTY)
        click("Creation date")
        expectText(ADD_PROPERTY)

        expectFile(WELCOME_FILE, containing = "---\ncreated: ")

        openProperty("created")
        clickOnRowOf("created", REMOVE_PROPERTY)

        expectNoText(ADD_PROPERTY)

        expectFile(WELCOME_FILE, containing = "# Welcome")

        if (Files.readString(file(WELCOME_FILE)).startsWith("---")) {
            throw com.testbuddy.CaseFailure("expected Welcome without a frontmatter")
        }
    }
}

private fun SuiteBuilder.propertiesSource() {
    automated(
        "1.14-05",
        "The properties' source is edited as written and saved like the text"
    ) {
        openPractice()
        click(ADD_PROPERTY)
        click("Show source")
        expectText("# Properties for the smoke test", true)
        val source = sourceField("page: 12")
        val yaml = source.fetchSemanticsNode().config[SemanticsProperties.EditableText]
        source.performTextReplacement(yaml.text.replace("page: 12", "page: 13"))
        expectFile(PRACTICE_FILE, containing = "  page: 13\n")
        noteText(PRACTICE_TEXT).clickWhenStill()
        clickIcon("Show properties")
        expectText("page: 13", true)
        expectText("book: Abuela's notebook", true)
    }
}

private fun SuiteBuilder.brokenProperties() {
    automated(
        "1.14-06",
        "Properties that are not valid YAML show as source, with why"
    ) {
        openPlaygroundNote(
            "Broken properties",
            "Its frontmatter is not valid YAML"
        )

        expectText("not valid YAML (line 2)", true)

        val source = sourceField(BROKEN_LINE)
        val yaml = source.fetchSemanticsNode().config[SemanticsProperties.EditableText]

        source.performTextReplacement(
            yaml
                .text
                .lines()
                .filterNot { it == BROKEN_LINE }
                .joinToString("\n")
        )

        expectNoText("not valid YAML (line 2)", true)

        expectFile(
            BROKEN_FILE,
            "---\ntitle: Broken on purpose\n---\n" + brokenBody()
        )

        noteText("Its frontmatter is not valid YAML").clickWhenStill()
        expectText("Broken on purpose")
    }
}

private fun SuiteBuilder.propertiesOfEachNote() {
    automated("1.14-07", "A property edited is saved, and every note shows its own") {
        openPractice()

        chooseNewStatus("draft", "cooked")

        expectFile(PRACTICE_FILE, containing = "status: cooked\n")

        openNote("Arepas", AREPAS_FLOUR)

        listOf("servings", "6").forEach { expectText(it) }

        listOf("#recipe", "#venezuelan", "Arepa", "Corn cakes").forEach {
            expectText(it, true)
        }
    }
}

/** Opens the status pill showing [current], picks "Add status…" and names a new one, [status]. */
private fun CaseScope.chooseNewStatus(current: String, status: String) {
    click(current)
    click("Add status…")
    type(status)
    press(Key.Enter)
}

private fun CaseScope.openPractice() {
    openPlaygroundNote(PRACTICE, PRACTICE_TEXT)
}

/** Types [item] in the empty field at the end of the list [property] and presses Enter. */
private fun CaseScope.addToList(property: String, item: String) {
    onRowOf(
        property,
        hasSetTextAction() and hasText("")
    ).clickWhenStill()

    type(item)
    press(Key.Enter)
}

private fun CaseScope.sourceField(part: String) = ui.onAllNodes(
    matcher = hasSetTextAction() and hasText(part, true)
)[0]

private fun brokenBody(): String =
    "# Broken properties\n\nIts frontmatter is not valid YAML: the properties show as source, with an explanation.\n"
