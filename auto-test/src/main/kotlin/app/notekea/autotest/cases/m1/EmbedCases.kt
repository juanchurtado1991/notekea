package app.notekea.autotest.cases.m1

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.editableText
import app.notekea.autotest.noteText
import app.notekea.autotest.top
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
    automated(
        "1.15-01",
        "Every embed shows as a frame, or a notice that says why it cannot"
    ) {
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

        // The frame of the note itself, under its line; the one inside Loop A is above the page's top by then.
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
    automated(
        "1.15-02",
        "Embeds inside embeds stop three notes deep and where they loop"
    ) {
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
    automated(
        "1.15-04",
        "A notice opens the note, or creates the one that does not exist"
    ) {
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
    automated(
        "1.15-05",
        "An embed's frame follows its line when text is typed above"
    ) {
        openEmbeds()
        expectText("Corn flour, rice and beans.")
        scrollNoteTo("Shopping basics › Dairy")
        val field = noteText(EMBEDS_TEXT)

        val text = field.editableText()

        field.clickWhenStill()
        // The empty line above the embed, which is a card and takes no text.
        val above = text.indexOf("![[Pantry]]") - 1
        field.performTextInputSelection(TextRange(above))
        field.performTextInput("Shopping\n")

        expectFile(
            "$PLAYGROUND/Editor/Embeds/$EMBEDS.md",
            containing = "Shopping\n\n![[Pantry]]"
        )

        // With the cursor on it the embed is still drawn.
        field.performTextInputSelection(TextRange(text.indexOf("![[Pantry]]")))
        expectText("Corn flour, rice and beans.")
    }
}

/** Goes back to the tab of Embeds practice, once it has scrolled back to where it was left. */
private fun CaseScope.backToEmbeds() {
    tab(EMBEDS).clickWhenStill()
    settle(SCROLL_RESTORE_MILLIS)
    ui.waitForIdle()
}

/** Opens Embeds practice with the cursor in its title, so every embed shows its frame. */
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

/** Fails unless [texts] first show in that order down the note, each found from the note's top. */
private fun CaseScope.expectOrderInNote(texts: List<String>) {
    val places = texts.map { placeInNote(it) }

    if (places != places.sorted()) {
        throw CaseFailure("expected ${texts.joinToString()} in that order")
    }
}

/** How far down the note [text] first shows: where it is on screen plus how far the note is scrolled. */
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

private fun CaseScope.noteColumn() = ui.onAllNodes(
    matcher =
        hasScrollAction() and hasVerticalScroll and inNote
)[0]

/**
 * Scrolls the open note, a step at a time from its top, until [text] is drawn on screen in it: the note draws only the
 * blocks on screen. An embedded note is read once its frame is on screen, and a slow machine scrolls past the frame
 * before its text shows: a second pass waits at every step.
 */
internal fun CaseScope.scrollNoteTo(text: String) {
    val isFound = scrollPassTo(
        text,
        0L
    ) || scrollPassTo(
        text,
        SLOW_STEP_MILLIS
    )

    if (!isFound) throw CaseFailure("expected \"$text\" in the note")
}

/** One pass down the note from its top; at each step [text] has [stepMillis] to show. False if it never does. */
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
            // Near the column's top, so what follows it (a frame's buttons) is on screen too.
            val columnTop = column.top()

            column.performSemanticsAction(SemanticsActions.ScrollBy) {
                it(
                    0f,
                    top - columnTop - TOP_MARGIN
                )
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

private val hasVerticalScroll = SemanticsMatcher.keyIsDefined(
    SemanticsProperties.VerticalScrollAxisRange
)
private const val SCROLL_TOP = 100_000f
private const val SCROLL_STEP = 300f
private const val TOP_MARGIN = 40f
private const val MAX_SCREENS = 40
private const val SLOW_STEP_MILLIS = 1_000L

// What the note's column holds, between the sidebar and the side panel, not the tree's rows of the same names.
private val inNote = SemanticsMatcher("in the note") { node ->
    node.boundsInRoot.center.x in SIDEBAR_RIGHT..SIDE_PANEL_LEFT
}
private const val SIDEBAR_RIGHT = 390f
private const val SIDE_PANEL_LEFT = 930f
