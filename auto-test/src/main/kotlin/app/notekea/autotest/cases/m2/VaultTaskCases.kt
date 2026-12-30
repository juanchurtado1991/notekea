package app.notekea.autotest.cases.m2

import androidx.compose.ui.test.hasTestTag
import app.notekea.autotest.cases.m1.SAMPLE
import app.notekea.autotest.cases.m1.openSample
import app.notekea.autotest.clickLast
import app.notekea.autotest.expectLineSelected
import app.notekea.autotest.expectOrderOnScreen
import app.notekea.core.presentation.TestTags
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val TASKS = "Tasks"
private const val DEMO_TASK = "Record a demo video"
private const val EDITED_TASK = "Record a short demo video"
private const val FLAT_TASK = "Find a flat near the river"
private const val LAUNCH_FILE = "$SAMPLE/Projects/Notekea launch.md"

fun SuiteBuilder.vaultTaskCases() {
    tasksTab()
    groupsAndLimits()
    checkingATask()
    changedOutside()
    openingATask()
    cardsLook()
}

private fun SuiteBuilder.tasksTab() {
    automated("2.11-01", "The Tasks tab lists the vault's tasks by note") {
        openSample()
        clickIcon(TASKS)
        expectText("By note")
        scrollToTask("Record a demo video")
        expectText("Record a demo video")
    }
}

private fun SuiteBuilder.groupsAndLimits() {
    automated("2.11-02", "Tasks group by date and are limited by folder and done") {
        openSample()

        clickIcon(TASKS)
        click("By date")

        // Write the announcement has a fixed date and stays overdue; Book the flights moves with today.
        expectOrderOnScreen(listOf("Overdue", "Write the announcement 2026-10-30", "No date"))

        expectNoText("A done task")
        click("Show done")
        scrollToTask("A done task")
        expectText("Done")
        click("Folder")
        clickLast("Projects")
        expectText("4 open of 5 tasks")
        expectText("Finish the editor")
        expectNoText("An open task")
    }
}

private fun SuiteBuilder.checkingATask() {
    automated("2.11-03", "A task checked or unchecked in the tab is written to its note") {
        openSample()
        clickIcon(TASKS)
        click("Folder")
        clickLast("Projects")
        clickIcon("Task: $DEMO_TASK")
        expectNoText(DEMO_TASK)
        expectFile(LAUNCH_FILE, containing = "- [x] $DEMO_TASK")
        click("Show done")
        clickIcon("Task: $DEMO_TASK")
        expectFile(LAUNCH_FILE, containing = "- [ ] $DEMO_TASK")
        click("Hide done")
        expectText(DEMO_TASK)
    }
}

private fun SuiteBuilder.changedOutside() {
    automated("2.11-04", "A task changed outside Notekea shows its new text in the Tasks tab") {
        openSample()
        clickIcon(TASKS)
        scrollToTask(DEMO_TASK)

        val launch = file(LAUNCH_FILE)
        Files.writeString(launch, Files.readString(launch).replace(DEMO_TASK, EDITED_TASK))

        scrollToTask(EDITED_TASK)
        expectNoText(DEMO_TASK)
    }
}

private fun SuiteBuilder.openingATask() {
    automated("2.11-05", "A task's text opens its note at the task") {
        openSample()
        clickIcon(TASKS)
        scrollToTask(FLAT_TASK)
        click(FLAT_TASK)
        expectLineSelected(FLAT_TASK)
    }
}

private fun SuiteBuilder.cardsLook() {
    manual("2.11-06", ManualReason.EYES) {
        prepare(SAMPLE)
        title("La pestaña Tareas muestra notas y fechas como tarjetas")

        steps(
            "1. En Notekea, abre la Sample Vault (mira DATOS DE PRUEBA arriba).\n2. Haz clic " +
                "en Tareas en la barra de la izquierda y mira la pestaña.\n3. Haz clic en " +
                "Mostrar terminadas y luego en Por fecha."
        )

        expected(
            "Cada nota es una tarjeta sobre un fondo suave: su icono en el color de su " +
                "carpeta, su nombre, su carpeta y, al final de la tarjeta, una barra con \"N de " +
                "M terminadas\"; debajo, sus tareas, con una fecha vencida en rojo. Por fecha, " +
                "cada grupo es una tarjeta con su cuenta: Vencidas en rojo, Hoy en azul, y cada " +
                "tarea nombra su nota."
        )
    }
}

// Only the tab's list: scrolling the tree's too takes a slow machine the whole wait.
private fun CaseScope.scrollToTask(text: String) {
    scrollTo(text, list = hasTestTag(TestTags.TASKS))
}
