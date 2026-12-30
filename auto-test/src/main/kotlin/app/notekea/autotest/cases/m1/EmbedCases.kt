package app.notekea.autotest.cases.m1

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.editableText
import app.notekea.autotest.noteText
import app.notekea.autotest.top
import app.notekea.core.presentation.TestTags
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.SuiteBuilder
import com.testbuddy.shownNodes

private const val EMBEDS = "Embeds practice"
private const val EMBEDS_TEXT = "A chain of notes, each embedding the next"
private const val CIRCULAR = "Circular embed: this note is already shown above, so it stops here."
private const val OPEN_NOTE = "Open note"
private const val SCROLL_RESTORE_MILLIS = 500L

fun SuiteBuilder.embedCases() {
    embedsInOrder()
    nestedEmbeds()
    blockEmbeds()
    embedNotices()
    embedsInEdit()
}

private fun SuiteBuilder.embedsInOrder() {
    automated("1.15-01", "Every embed shows as a frame, or a notice that says why it cannot") {
        openEmbeds()

        expectOrderInNote(
            listOf(
                "Pantry",
                "Loop A",
                "Shopping basics › Dairy",
                "Shopping basics › Dessert",
                "Blocks › ^dough",
                "Blocks › ^corn",
                "Blocks › ^prices",
                "Blocks › ^nothing",
                "Weekend menu"
            )
        )

        scrollNoteTo("A note that embeds itself:")
        expectText(CIRCULAR)

        listOf(
            "Fresh cheese",
            "Butter",
            "Shopping basics has no heading “Dessert”.",
            "Blocks has no block “^nothing”.",
            "This note does not exist yet.",
            "Create note"
        ).forEach { scrollNoteTo(it) }

        scrollNoteTo("Weekend menu")

        expectText("see Pantry", true)
    }
}

private fun SuiteBuilder.nestedEmbeds() {
    automated("1.15-02", "Embeds inside embeds stop three notes deep and where they loop") {
        openEmbeds()

        listOf("Corn flour, rice and beans.", "Shelf", "Bin", "Deep corner", "Loop B").forEach {
            expectText(it)
        }

        expectText("Too deep to show: embeds go 3 notes deep at most.")
        expectOrderInNote(listOf("Pantry", "Shelf", "Bin", "Deep corner"))
        expectOrderInNote(listOf("Loop A", "Loop B", CIRCULAR))
        scrollNoteTo("Pantry")

        ui.waitUntil(timeoutMillis = waitMillis) {
            ui
                .onAllNodes(hasContentDescription("Arepas plate.png"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        expectNoText("place:", true)
    }
}

private fun SuiteBuilder.blockEmbeds() {
    automated("1.15-03", "A block embed shows only that block, without its marker") {
        openEmbeds()
        scrollNoteTo("Soak the corn flour for ten minutes, then shape the dough into discs.")
        scrollNoteTo("Buy fresh corn")
        scrollNoteTo("Blocks › ^prices")

        listOf("Item", "Price", "Flour", "Cheese").forEach {
            expectText(it, true)
        }

        expectNoText("^dough", false)

        expectNoText("Buy fresh corn ^corn", true)
    }
}

private fun SuiteBuilder.embedNotices() {
    automated("1.15-04", "A notice opens the note, or creates the one that does not exist") {
        openEmbeds()
        clickTextOnRowOf("Shopping basics › Dessert", OPEN_NOTE)
        tab("Shopping basics")
        backToEmbeds()
        clickTextOnRowOf("Deep corner", OPEN_NOTE)
        tab("Deep corner")
        backToEmbeds()
        clickTextOnRowOf("Weekend menu", "Create note")
        expectFile("$PLAYGROUND/Weekend menu.md")
        tab("Weekend menu")
        backToEmbeds()
        scrollNoteTo("Weekend menu")
        expectNoText("This note does not exist yet.")
    }
}

private fun SuiteBuilder.embedsInEdit() {
    automated("1.15-05", "An embed's frame follows its line when text is typed above") {
        openEmbeds()
        expectText("Corn flour, rice and beans.")
        scrollNoteTo("Shopping basics › Dairy")
        val field = noteText(EMBEDS_TEXT)

        val text = field.editableText()

        field.clickWhenStill()
        val above = text.indexOf("![[Pantry]]") - 1
        field.performTextInputSelection(TextRange(above))
        field.performTextInput("Shopping\n")

        expectFile("$PLAYGROUND/Editor/Embeds/$EMBEDS.md", containing = "Shopping\n\n![[Pantry]]")

        field.performTextInputSelection(TextRange(text.indexOf("![[Pantry]]")))
        expectText("Corn flour, rice and beans.")
    }
}

private fun CaseScope.backToEmbeds() {
    tab(EMBEDS).clickWhenStill()
    settle(SCROLL_RESTORE_MILLIS)
    ui.waitForIdle()
}

private fun CaseScope.openEmbeds() {
    openPlaygroundNote(EMBEDS, EMBEDS_TEXT)
    cursorToNoteStart()
}

private fun CaseScope.clickTextOnRowOf(rowText: String, text: String) {
    scrollNoteTo(rowText)

    onRowOf(
        rowText,
        hasText(text = text) and inNote,
        hasText(text = rowText) and inNote
    ).clickWhenStill()
}

private fun CaseScope.expectOrderInNote(texts: List<String>) {
    val places = texts.map { placeInNote(it) }

    if (places != places.sorted()) {
        throw CaseFailure("expected ${texts.joinToString()} in that order")
    }
}

private fun CaseScope.placeInNote(text: String): Float {
    scrollNoteTo(text)

    var place = 0f

    // An embed read again just now takes its text off the page for a moment.
    waitFor("expected \"$text\" to stay in the note") {
        val scrolled = noteColumn()
            .fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
            .value()

        val top = firstShownTop(text)
        if (top != null) place = top + scrolled
        top != null
    }

    return place
}

private fun CaseScope.noteColumn() = ui.onAllNodes(hasTestTag(TestTags.NOTE))[0]

/** The note draws only visible blocks, and a slow machine can pass an embed before it loads, hence two passes. */
internal fun CaseScope.scrollNoteTo(text: String) {
    val isFound = scrollPassTo(text, 0L) || scrollPassTo(text, SLOW_STEP_MILLIS)

    if (!isFound) throw CaseFailure("expected \"$text\" in the note")
}

private fun CaseScope.scrollPassTo(text: String, stepMillis: Long): Boolean {
    val column = noteColumn()
    column.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -SCROLL_TOP) }

    repeat(MAX_SCREENS) {
        if (stepMillis > 0) {
            runCatching {
                ui.waitUntil(timeoutMillis = stepMillis) {
                    firstShownTop(text = text) != null
                }
            }
        }

        val top = firstShownTop(text)

        if (top != null) {
            // Near the column's top, so what follows it, such as a frame's buttons, is on screen too.
            val columnTop = column.top()

            column.performSemanticsAction(SemanticsActions.ScrollBy) {
                it(0f, top - columnTop - TOP_MARGIN)
            }

            ui.waitForIdle()

            return true
        }

        column.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, SCROLL_STEP) }
        ui.waitForIdle()
    }

    return false
}

// A node can leave between finding it and measuring it: gone counts as not shown.
private fun CaseScope.firstShownTop(text: String): Float? = ui
    .shownNodes(hasText(text = text) and inNote)
    .mapNotNull { node -> runCatching { node.top() }.getOrNull() }
    .minOrNull()

private const val SCROLL_TOP = 100_000f
private const val SCROLL_STEP = 300f
private const val TOP_MARGIN = 40f
private const val MAX_SCREENS = 40
private const val SLOW_STEP_MILLIS = 1_000L

private val inNote = hasAnyAncestor(hasTestTag(TestTags.NOTE))
