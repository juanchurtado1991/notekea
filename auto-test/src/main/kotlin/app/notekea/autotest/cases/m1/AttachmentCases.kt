package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import app.notekea.autotest.clickInTree
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.noteText
import app.notekea.autotest.renameInTree
import com.testbuddy.CaseScope
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val EMBED_TRIES = 10
private const val EMBED_WAIT_MILLIS = 1_000L
private const val IMAGES_NOTE = "Images and files"
private const val IMAGES_FILE = "$PLAYGROUND/Editor/Images and files.md"
private const val IMAGES_SHOWN = "A picture at its own size"

/** The cases of 1.8 the program checks: embeds as text, the attachments folder and notes shown in a note. */
fun SuiteBuilder.attachmentCases() {
    embedsInEdit()
    attachmentFiles()
    embeddedNotes()
    attachmentSystemCases()
    attachmentManualCases()
}

private fun SuiteBuilder.embedsInEdit() {
    automated("1.8-02", "Embed lines keep their text and move with it") {
        openPlaygroundNote(IMAGES_NOTE, IMAGES_SHOWN)

        val original = Files.readString(file(IMAGES_FILE))

        listOf("![[Arepas plate.png|200]]", "![[Weekly menu.pdf]]", "![[Lost photo.png]]").forEach {
            expectText(it, true)
        }

        val field = noteText(IMAGES_SHOWN)
        // The note opens with a title, whose mark is not seen: Enter at its start makes a line over it.
        cursorToNoteStart()
        press(Key.Enter)
        press(Key.DirectionUp)
        type("A line at the top.")

        expectFile(IMAGES_FILE, "A line at the top.\n$original")

        val body = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text

        if (!body.startsWith("A line at the top.")) {
            throw com.testbuddy.CaseFailure("expected the new line first")
        }
    }
}

private fun SuiteBuilder.attachmentFiles() {
    automated(
        "1.8-12",
        "The attachments folder lists every file, each opening in a tab"
    ) {
        openPlayground()

        clickInTree("attachments")

        listOf(
            "Arepas plate.png",
            "Weekly menu.pdf",
            "broken.png",
            "shopping.txt",
            "Market photo.jpg"
        ).forEach { expectText(it) }

        clickInTree("Arepas plate.png")

        expectText("Image · 480 × 240", true)

        clickInTree("Weekly menu.pdf")
        // A PDF opens as its pages (4.5), with the system's app one click away.
        expectText("Open in the system’s app")
        clickInTree("broken.png")

        expectText("Notekea can’t show this file here.", true)

        renameInTree("shopping.txt", "groceries.txt")

        expectFile("$PLAYGROUND/attachments/groceries.txt")
        expectNoFile("$PLAYGROUND/attachments/shopping.txt")
    }
}

private fun SuiteBuilder.embeddedNotes() {
    automated("1.8-13", "A note, and a section of it, shown inside another note") {
        openPlaygroundNote(IMAGES_NOTE, IMAGES_SHOWN)

        cursorToNoteStart()

        scrollToEmbedded("What the kitchen always needs.")

        expectText("What the kitchen always needs.", true)

        scrollTo("Shopping basics › Dairy")
        expectText("Shopping basics › Dairy")

        expectNoText("tags: [shopping]", true)

        click("Shopping basics › Dairy")

        ui.waitUntilAtLeastOneExists(
            hasSetTextAction() and hasText("Shopping basics"),
            10_000
        )
    }
}

/**
 * Scrolls to [text] of a note embedded in the open one. It is read after the note, and until then no list holds its
 * text (macOS's runner failed 1.8-13 that way on a busy machine): the scroll is tried again for a while.
 */
internal fun CaseScope.scrollToEmbedded(text: String) {
    repeat(EMBED_TRIES - 1) {
        val isFound = runCatching { scrollTo(text, true) }.isSuccess
        if (isFound) return
        settle(EMBED_WAIT_MILLIS)
    }

    scrollTo(text, true)
}
