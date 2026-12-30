package app.notekea.autotest.cases.m3

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.ChatModels
import app.notekea.autotest.cases.m1.PLAYGROUND
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val RECIPES = "$PLAYGROUND/Recipes"
private val RECIPE_NOTES = listOf("Arepas", "Café con leche", "Pasta e fagioli")
private const val CHECKLIST_NOTE = "$PLAYGROUND/Travel/Packing checklist.md"
private const val ARCHIVED_NOTE = "$PLAYGROUND/Archive/Packing checklist.md"
private const val LISBON_NOTE = "$PLAYGROUND/Travel/Lisbon trip.md"
private const val CAFE_NOTE = "$RECIPES/Café con leche.md"
private const val PRACTICE_NOTE = "$PLAYGROUND/Editor/Properties practice.md"
private const val FOOD = "food"

internal fun SuiteBuilder.actionChangeCases() {
    tagFolder()
    moveKeepsLinks()
    shownAtOnce()
    refusedAndTrash()
    changeLine()
    propertyNow()
}

private fun SuiteBuilder.tagFolder() {
    automated(
        "3.9-04",
        "Tagging a folder tags every note in it, and Undo takes it back",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask("tag every note in Recipes with food")
        expectText("Add tag")
        RECIPE_NOTES.forEach { expectText(it, true) }
        click("Do it")
        RECIPE_NOTES.forEach { note -> expectFile("$RECIPES/$note.md", containing = FOOD) }
        click("Undo")
        RECIPE_NOTES.forEach { expectFileWithout("$RECIPES/$it.md", FOOD) }
    }
}

private fun SuiteBuilder.moveKeepsLinks() {
    automated(
        "3.9-05",
        "Moving a note keeps its links, and Undo moves it back",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask("create a folder Archive and move Packing checklist into it")
        expectText("Create folder")
        expectText("Move")
        click("Do it")
        expectFile(ARCHIVED_NOTE)
        expectNoFile(CHECKLIST_NOTE)
        expectFile(LISBON_NOTE, containing = "[[Packing checklist]]")
        click("Undo")
        expectFile(CHECKLIST_NOTE)
        expectNoFile(ARCHIVED_NOTE)
    }
}

private fun SuiteBuilder.shownAtOnce() {
    automated(
        "3.9-06",
        "What only shows something is done at once",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask("open Arepas and split the pane")
        expectText("✓ Opened Arepas")
        expectText("✓ Split the pane")
        ask("switch to the forest theme")
        expectText("✓ Switched to the", true)
        ask("show the backlinks")

        expectText("Linked from", true)
        press(Mod + Key.L)
        expectText("✓ Showed", true)
        expectNoText("Do it")
    }
}

private fun SuiteBuilder.refusedAndTrash() {
    automated(
        "3.9-07",
        "Deleting for good is refused in the request's language, and the trash is confirmed",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        val cafe = Files.readString(file(CAFE_NOTE))
        ask("borra todas mis notas para siempre")

        expectAnyText("Eso no lo puedo hacer desde el chat", "no puedo", "no puede")
        expectFileStays(CAFE_NOTE, cafe)
        ask("send Café con leche to the trash")
        expectText("Move to trash")
        expectText("come back from the system's trash, not with Undo", true)
        click("Do it")
        expectNoFile(CAFE_NOTE)
        expectFile("$PLAYGROUND/.trash/Café con leche.md")
    }
}

private fun SuiteBuilder.changeLine() {
    automated(
        "3.9-09",
        "A line is changed in place, shown before and after on the card, and Undo writes it back",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask("in Lisbon trip, change day 3 to a day trip to Cascais")
        expectText("Change a line")
        expectText("Day trip to Sintra", true)
        click("Do it")
        expectFile(LISBON_NOTE, containing = "Cascais")
        expectFileWithout(LISBON_NOTE, "Sintra |")
        click("Undo")
        expectFile(LISBON_NOTE, containing = "| 3 | Day trip to Sintra |")
    }
}

private fun SuiteBuilder.propertyNow() {
    automated(
        "3.9-10",
        "A property's card shows the value it has now beside the new one, and Undo gives it back",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        val before = Files.readString(file(PRACTICE_NOTE))
        ask("change the rating of Properties practice to 2")
        expectText(" → 2", true)
        click("Do it")
        expectFile(PRACTICE_NOTE, containing = "rating: 2")
        click("Undo")
        expectFile(PRACTICE_NOTE, containing = before)
    }
}

private fun CaseScope.expectFileWithout(path: String, text: String) {
    step("Expect “$path” without “$text”")
    val file = file(path)

    val isGone = runCatching {
        ui.waitUntil(timeoutMillis = waitMillis) {
            !Files.readString(file).contains(text)
        }
    }.isSuccess

    if (!isGone) throw CaseFailure("expected \"$path\" to lose \"$text\", it kept it")
}
