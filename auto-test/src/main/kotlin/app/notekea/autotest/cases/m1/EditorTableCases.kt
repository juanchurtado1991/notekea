package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

// A drawn task has the room of its box, but not the dash it is written with.
private const val DRAWN_TASK = "[ ] Knead the dough"
private const val LISBON = "Lisbon trip"
private const val LISBON_TEXT = "Before leaving"
private const val LAST_ROW = "| 3 | Day trip to Sintra and Pena a\\|b |"

/** The cases of a table edited by cells, part of 1.5 since One editing mode (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.editorTableCases() {
    cellsEdited()
    tableBarLook()
    drawnAgainUnder()
}

private fun SuiteBuilder.cellsEdited() {
    automated(
        "1.5-14",
        "A table is edited by cells: typing, Tab, and the bar's rows and columns"
    ) {
        openPlaygroundNote(LISBON, LISBON_TEXT)
        cursorAt("Day trip to Sintra", part = LISBON_TEXT)
        type(" and Pena a|b")
        expectInNote(LAST_ROW, LISBON_TEXT)
        press(Key.Tab)
        expectInNote("$LAST_ROW\n|  |  |", LISBON_TEXT)
        type("4")
        press(Key.Tab)
        type("Beach")
        expectInNote("| 4 | Beach |", LISBON_TEXT)
        clickIcon("Insert column right")
        expectInNote("| Day | Plan |  |", LISBON_TEXT)
        clickIcon("Delete row")
        expectInNote("$LAST_ROW  |\n\n", LISBON_TEXT)
    }
}

private fun SuiteBuilder.tableBarLook() {
    manual("1.5-15", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("La celda de una tabla, su barra y su menú")

        steps(
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Abre " +
                "la nota Travel › Lisbon trip y haz clic en la celda \"Alfama walk, tram " +
                "28\".\n3. Pulsa Tab, Shift+Tab, Enter y las flechas.\n4. En la barra sobre la " +
                "tabla haz clic en Centrar la columna y luego en Alinear la columna a la " +
                "derecha.\n5. Haz clic derecho en otra celda.\n6. Pulsa la flecha abajo en la " +
                "última fila.\n7. Haz clic en Fuente (</>) al final de la barra de herramientas."
        )

        expected(
            "La celda en la que hiciste clic tiene un marco del color de acento con el " +
                "cursor dentro, y sobre la tabla aparece una barra pequeña: insertar fila arriba " +
                "y abajo, insertar columna a la izquierda y a la derecha, alinear a la " +
                "izquierda, al centro y a la derecha, eliminar fila, eliminar columna, cada una " +
                "con su descripción emergente. Tab y Shift+Tab van a la celda siguiente y a la " +
                "anterior, Enter a la celda de abajo, las flechas a las celdas vecinas. La " +
                "columna se dibuja centrada y luego alineada a la derecha. El clic derecho mueve " +
                "el cursor a esa celda y ofrece las acciones de la barra. Abajo en la última " +
                "fila sale de la tabla y la barra desaparece. Fuente muestra la tabla tal como " +
                "está escrita, con su segunda fila indicando la alineación (--:)."
        )
    }
}

private fun SuiteBuilder.drawnAgainUnder() {
    automated(
        "1.5-16",
        "A list is drawn again once the cursor is two lines under it"
    ) {
        openFormatting()
        cursorAtEnd()
        type("\n\n- [ ] Knead the dough\n\n")

        // Drawn, the task is a text of its own; as written it is only part of the note's.
        expectText(DRAWN_TASK)
        type("After the list")
        expectInNote("- [ ] Knead the dough\n\nAfter the list")
    }
}
