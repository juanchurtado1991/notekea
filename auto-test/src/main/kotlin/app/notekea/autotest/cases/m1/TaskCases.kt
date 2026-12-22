package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.hasContentDescription
import app.notekea.autotest.cursorToNoteStart
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder
import com.testbuddy.isShown
import java.nio.file.Files

private const val TASKS_NOTE = "Tasks and callouts"
private const val TASKS_FILE = "$PLAYGROUND/Editor/Tasks and callouts.md"
private const val SHOWN = "Buy corn flour"
private const val OPEN_TASKS =
    "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Abre la nota Editor › Tasks and callouts."

/** The cases of 1.7, tasks and callouts (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.taskCases() {
    tasksShowAsCheckboxes()
    checkboxClick()
    toggleWithShortcut()
    calloutColors()
    calloutFolding()
    nestedCallouts()
}

private fun SuiteBuilder.tasksShowAsCheckboxes() {
    automated("1.7-01", "Tasks show as checkboxes, the done ones checked") {
        openPlaygroundNote(TASKS_NOTE, SHOWN)

        // The note is a lazy list: the callout's two tasks are made once the page is scrolled to them.
        expectTasks(listOf(false, true, false, false, true, false, true))
        scrollTo("A finished task inside a callout", true)
        expectLastTasks(listOf(false, true))
    }
}

private fun SuiteBuilder.checkboxClick() {
    automated("1.7-02", "Clicking a task's checkbox checks it in the file") {
        openPlaygroundNote(TASKS_NOTE, SHOWN)
        clickFirstTaskBox()
        expectFile(TASKS_FILE, containing = "- [x] Buy corn flour")
        clickFirstTaskBox()
        expectFile(TASKS_FILE, containing = "- [ ] Buy corn flour")
    }
}

private fun SuiteBuilder.toggleWithShortcut() {
    automated(
        "1.7-03",
        "Mod+Enter checks the task on the cursor's line, and nothing else"
    ) {
        openPlaygroundNote(TASKS_NOTE, SHOWN)
        clickWords("Arepas on Monday")
        press(Mod + Key.Enter)
        expectFile(TASKS_FILE, containing = "- [x] Arepas on Monday")
        press(Mod + Key.Enter)
        expectFile(TASKS_FILE, containing = "- [ ] Arepas on Monday")
        val before = Files.readString(file(TASKS_FILE))
        clickWords("A summary of the week.")
        press(Mod + Key.Enter)
        expectFileStays(TASKS_FILE, before)
    }
}

private fun SuiteBuilder.calloutColors() {
    manual("1.7-04", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("Los destacados se ven como tarjetas, cada uno en su color")
        steps("$OPEN_TASKS\n3. Desplázate por las secciones Callouts y Aliases.")

        expected(
            "Cada destacado es una tarjeta con un icono y un título. Note, Abstract, Info, " +
                "To do, Tip, Success, Question y Example son azules; Warning y \"Caution is a " +
                "warning\" naranjas; Failure, Danger y Bug rojos; Quote gris. \"TL;DR is an " +
                "abstract\" se ve como Abstract y \"An unknown type is a note\" como Note. No se " +
                "ve texto [! en ningún lugar."
        )
    }
}

private fun SuiteBuilder.calloutFolding() {
    automated("1.7-05", "A folded callout opens and folds with a click on its title") {
        openPlaygroundNote(TASKS_NOTE, SHOWN)

        // In the cursor's block the words are the editor's text, not a callout.
        cursorToNoteStart()
        scrollTo("A folded question", true)
        expectNoText("This text is hidden until the title is clicked.")
        clickWords("A folded question")
        expectText("This text is hidden until the title is clicked.")
        clickWords("A folded question")
        expectNoText("This text is hidden until the title is clicked.")
        expectText("This text is shown until the title is clicked.")
        clickWords("An open tip")
        expectNoText("This text is shown until the title is clicked.")
    }
}

private fun SuiteBuilder.nestedCallouts() {
    manual("1.7-06", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("Destacados dentro de destacados, y código dentro de un destacado")
        steps("$OPEN_TASKS\n3. Mira la sección Nesting y el destacado Example.")

        expected(
            "\"Level one\" contiene \"Level two\", que contiene \"Level three\", cada uno en " +
                "su color. El destacado Example muestra val servings = 6 como código coloreado, " +
                "sin signos >. La última cita es una cita simple con una barra a su izquierda."
        )
    }
}

/** Waits until the tasks drawn are checked or not as [states] say, in the note's order. */
private fun CaseScope.expectTasks(states: List<Boolean>) {
    step("Expect ${states.size} tasks, ${states.count { it }} of them checked")
    awaitTasks(states) { it }
}

/** Waits until the last tasks drawn are checked or not as [states] say, in the note's order. */
private fun CaseScope.expectLastTasks(states: List<Boolean>) {
    step("Expect the last ${states.size} tasks, ${states.count { it }} of them checked")
    awaitTasks(states) { it.takeLast(states.size) }
}

private fun CaseScope.awaitTasks(expected: List<Boolean>, pick: (List<Boolean>) -> List<Boolean>) {
    fun drawn(): List<Boolean> = taskBoxes().map {
        it.config.getOrNull(SemanticsProperties.StateDescription) == "checked"
    }

    try {
        ui.waitUntil(timeoutMillis = 10_000) {
            pick(drawn()) == expected
        }
    } catch (exception: ComposeTimeoutException) {
        throw CaseFailure(
            message = "expected the tasks checked as $expected, they are ${pick(drawn())}"
        ).apply { initCause(exception) }
    }
}

private fun CaseScope.taskBoxes() = ui
    .onAllNodes(hasContentDescription("Task"))
    .fetchSemanticsNodes()

private fun CaseScope.clickFirstTaskBox() {
    val boxes = ui.onAllNodes(hasContentDescription("Task"))
    ui.waitUntil(timeoutMillis = 10_000) { boxes.fetchSemanticsNodes().isNotEmpty() }
    val count = boxes.fetchSemanticsNodes().size

    val shown = (0 until count)
        .map {
            boxes[it]
        }.filter { it.isShown() }

    shown.minBy { it.fetchSemanticsNode().boundsInRoot.top }.clickWhenStill()
}
