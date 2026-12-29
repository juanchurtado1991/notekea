package app.notekea.autotest.cases.m2

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasText
import app.notekea.autotest.cases.m1.HOME
import app.notekea.autotest.cases.m1.SAMPLE
import app.notekea.autotest.cases.m1.openSample
import app.notekea.autotest.clickLast
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.expectOrderOnScreen
import app.notekea.autotest.openNote
import app.notekea.autotest.relaunch
import app.notekea.autotest.scrollInNote
import app.notekea.autotest.typeAtEnd
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

private const val STATE_BLOCKS = "\n\n```query\nfilters:\n  - property: rating\n    condition: more than\n" +
    "    value: 99\n```\n\n```query\nsorted: rating\n```\n\n```query\ncolumns: [mood]\n```\n"
private const val OPEN_QUERY =
    "1. En Notekea, abre la Sample Vault (mira DATOS DE PRUEBA arriba).\n2. Haz clic en Kanban en la barra de la izquierda, luego en Tabla y en Filtros."

/** The vault query cases: the Query tab and the query blocks of notes. */
fun SuiteBuilder.queryCases() {
    queryTab()
    booksByRating()
    projectsAndMeetings()
    cellsEditNotes()
    savedInANote()
    queryStates()
    queryInObsidian()
}

private fun SuiteBuilder.queryTab() {
    automated("2.10-01", "The Query tab lists the vault's notes") {
        openSample()
        openQueryTable()
        expectText("Add filter")
        expectText("40 of 40 notes")
    }
}

private fun SuiteBuilder.booksByRating() {
    automated(
        "2.10-02",
        "Books by rating list the right notes, in order, and the query stays"
    ) {
        openSample()
        openQueryTable()
        addFolderRule("Books")
        addRule("rating", "more than", "4")
        expectText("Deep Work")
        expectText("Dune")
        expectNoText("Sapiens")
        click("4")
        clearText()
        type("3")
        press(Key.Enter)
        expectText("Sapiens")
        sortBy("rating")
        expectOrderOnScreen(listOf("Sapiens", "Dune"))
        click("Sort")
        scrollTo("High first")
        clickLast("High first")
        expectOrderOnScreen(listOf("Dune", "Sapiens"))
        relaunch()
        expectText(HOME)
        openQueryTable()
        expectOrderOnScreen(listOf("Dune", "Sapiens"))
    }
}

private fun SuiteBuilder.projectsAndMeetings() {
    automated(
        "2.10-03",
        "Projects by status and meetings by date list the right notes"
    ) {
        openSample()

        openQueryTable()
        addFolderRule("Projects")
        sortBy("status")

        expectOrderOnScreen(
            listOf("Notekea launch", "Kitchen renovation", "Garden plan", "Trip to Lisbon")
        )

        clickIcon("Remove filter")
        addFolderRule("Meetings")

        addRule("date", "after", "2026-10-22")

        sortBy("date")

        expectOrderOnScreen(
            listOf("2026-10-23 Design review", "2026-10-24 Budget", "Retro October")
        )

        expectNoText("Vendor call")

        addRule("rating", "more than", "high")

        expectText("Retro October")
        expectNoText("No notes match these filters")
    }
}

private fun SuiteBuilder.cellsEditNotes() {
    manual("2.10-04", ManualReason.EYES) {
        prepare(SAMPLE)
        title("Una celda edita su nota, y una edición en la nota llega a la tabla")

        steps(
            "$OPEN_QUERY\n3. Agrega el filtro Carpeta, Books, y las columnas rating y " +
                "finished.\n4. Cambia el rating de un libro en su celda, pulsa Enter y haz clic " +
                "en su casilla finished.\n5. Haz clic en el nombre del libro y mira sus " +
                "propiedades.\n6. Cambia ahí su rating y vuelve a la pestaña Consulta."
        )

        expected(
            "La tabla muestra cada cambio al instante. La nota tiene el nuevo rating y " +
                "finished, y el resto de su frontmatter sin cambios. En menos de un segundo " +
                "después del paso 6 la tabla muestra el nuevo rating de la nota."
        )
    }
}

private fun SuiteBuilder.savedInANote() {
    automated(
        "2.10-05",
        "A query saved in a note is a table in the note and YAML in its file"
    ) {
        openSample()
        openNote("Reading list", "Deep Work")
        openQueryTable()
        addFolderRule("Books")
        click("Save in Reading list")
        expectText("Saved in Reading list.")
        click("Save in Reading list")
        expectText("Reading list already holds this query.")
        expectFile("$SAMPLE/Books/Reading list.md", containing = "    value: Books\n```")
        click("Reading list")
        cursorToNoteStart()
        expectText("Folder is Books")
    }
}

private fun SuiteBuilder.queryStates() {
    automated(
        "2.10-06",
        "A broken block, an unknown property and no match each say so"
    ) {
        openSample()
        openNote("Reading list", "Deep Work")
        typeAtEnd("Deep Work", STATE_BLOCKS)
        cursorToNoteStart()
        expectText("This query can't be read")
        expectText("Line 1: a query holds only filters, sort and columns.")
        expectText("0 notes")
        // The note is a lazy list: the last block is made once the page is scrolled to it.
        scrollInNote("No note has the property mood.")
        expectText("No note has the property mood.")
    }
}

private fun SuiteBuilder.queryInObsidian() {
    manual("2.10-07", ManualReason.SYSTEM) {
        prepare(SAMPLE)
        title("Una nota con un bloque de consulta se abre sin cambios en Obsidian")

        steps(
            "1. Guarda una consulta en Books/Reading list, como en 2.10-05.\n2. Abre esa " +
                "bóveda en Obsidian y abre la nota, en la vista de lectura y en el modo fuente."
        )

        expected(
            "Obsidian muestra el bloque como un bloque de código, y el resto de la nota como " +
                "antes."
        )
    }
}

/** Opens the Kanban tab as its table, with the query's rules, sort and columns unfolded. */
internal fun CaseScope.openQueryTable() {
    clickIcon("Kanban")
    clickIcon("Table")
    val isFolded = ui.onAllNodes(hasText("Sort")).fetchSemanticsNodes().isEmpty()
    if (isFolded) click("Filters", true)
    expectText("Sort")
}

/** Adds the rule Folder is [folder], from the Add filter button or the + after the last rule. */
private fun CaseScope.addFolderRule(folder: String) {
    val hasButton = ui
        .onAllNodes(hasText("Add filter"))
        .fetchSemanticsNodes()
        .isNotEmpty()

    if (hasButton) click("Add filter") else clickIcon("Add filter")
    clickLast("Choose…")
    clickLast(folder)
}

/** Adds the rule [property] [condition] [value] after the last one, typing the value. */
private fun CaseScope.addRule(property: String, condition: String, value: String) {
    clickIcon("Add filter")
    clickLast("Folder")
    clickLast(property)
    clickLast("is")
    clickLast(condition)
    clickLast("Value")
    type(value)
    press(Key.Enter)
}

/** Sorts the table by [property], low first. */
private fun CaseScope.sortBy(property: String) {
    click("Sort")
    clickLast(property)
    press(Key.Escape)
}
