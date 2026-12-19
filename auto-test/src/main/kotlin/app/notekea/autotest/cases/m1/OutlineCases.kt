package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTextInput
import app.notekea.autotest.clickInOutline
import app.notekea.autotest.expectInOutline
import app.notekea.autotest.expectNoOutline
import app.notekea.autotest.inOutline
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.relaunch
import app.notekea.autotest.showOutline
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder
import com.testbuddy.WindowSize

private const val OUTLINE_NOTE = "Outline practice"
private const val OUTLINE_FILE = "$PLAYGROUND/Editor/Outline practice.md"
private const val OUTLINE_SHOWN = "Arepas guide"
private const val NARROW_WIDTH = 900
private const val NARROW_HEIGHT = 800
private const val NOTE_INFO = "Note info"

/** The cases of 1.9, the outline beside the note and the side panel (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.outlineCases() {
    outlineLists()
    outlineClick()
    outlineHighlight()
    outlineInSource()
    outlineKeyboard()
    sidePanelHides()
    narrowSidePanel()
    outlineOfNewNote()
    outlineInMargin()
}

private fun SuiteBuilder.outlineLists() {
    automated(id = "1.9-01", title = "The outline lists the headings, nested, and only headings") {
        openPlaygroundNote(name = OUTLINE_NOTE, shownText = OUTLINE_SHOWN)

        listOf(
            "Ingredients",
            "For the filling and the shopping list",
            "Steps",
            "Tip: resting the dough",
            "Cooking"
        )
            .forEach { expectInOutline(heading = it) }

        listOf("Not headings", "Serving", "Last section").forEach { expectInOutline(heading = it) }

        expectNoText(text = "#recipe")
        expectNoText(text = "a comment inside a code block")

        val isNested =
            left("Ingredients") < left("For the filling and the shopping list") &&
                left("Tip: resting the dough") == left("Cooking") &&
                left("Serving") < left("Steps")

        if (!isNested) throw CaseFailure(message = "expected the headings indented by their level")
    }
}

private fun SuiteBuilder.outlineClick() {
    automated(id = "1.9-02", title = "Clicking a heading goes there, ready to type") {
        openPlaygroundNote(name = OUTLINE_NOTE, shownText = OUTLINE_SHOWN)
        clickInOutline(heading = "Steps")
        type(text = " today")
        expectFile(path = OUTLINE_FILE, containing = "## Steps today")
        expectText(text = "Steps today")
        clickInOutline(heading = "Cooking")
        expectSelected(heading = "Cooking")
    }
}

private fun SuiteBuilder.outlineHighlight() {
    automated(id = "1.9-03", title = "The last heading stays highlighted after a click") {
        openPlaygroundNote(name = OUTLINE_NOTE, shownText = OUTLINE_SHOWN)
        clickInOutline(heading = "Last section")
        expectSelected(heading = "Last section")
    }
}

private fun SuiteBuilder.outlineInSource() {
    automated(id = "1.9-04", title = "The outline works in Source too") {
        openPlaygroundNote(name = OUTLINE_NOTE, shownText = OUTLINE_SHOWN)
        pressInWindow(shortcut = Mod + Key.E)
        clickInOutline(heading = "Serving")
        expectSelected(heading = "Serving")
    }
}

// Manual because, in an automated case, Mod+Shift+O does not move the keyboard from the note to the outline, while it
// does in the app (checked by the developer, 2026-10-29).
private fun SuiteBuilder.outlineKeyboard() {
    manual(id = "1.9-05", reason = ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title(text = "El índice con el teclado")

        steps(
            text =
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Abre " +
                "la nota Editor › Outline practice y haz clic en su texto.\n3. Pulsa " +
                "Ctrl+Shift+O (Cmd+Shift+O en macOS), luego dos veces la flecha abajo y Enter, y " +
                "escribe x.\n4. Pulsa de nuevo Ctrl+Shift+O (Cmd+Shift+O), luego Esc, y escribe " +
                "y.\n5. Deshaz las dos letras con Ctrl+Z (Cmd+Z)."
        )

        expected(
            text =
            "Ctrl+Shift+O abre el índice (en el margen de la nota, o desde su botón Outline " +
                "de la barra si la ventana es estrecha) con un anillo en el encabezado resaltado, y " +
                "las flechas lo mueven; Enter va a ese encabezado y la x se escribe al final de su " +
                "línea. Después de Esc el teclado vuelve a la nota y la y se escribe donde " +
                "estaba el cursor."
        )
    }
}

private fun SuiteBuilder.sidePanelHides() {
    automated(id = "1.9-06", title = "The side panel hides and shows, and stays as it was left") {
        openPlaygroundNote(name = OUTLINE_NOTE, shownText = OUTLINE_SHOWN)
        clickIcon(label = "Minimize side panel")
        expectNoText(text = NOTE_INFO)
        clickIcon(label = "Side panel")
        expectText(text = NOTE_INFO)
        press(shortcut = Mod + Shift + Key.Backslash)
        expectNoText(text = NOTE_INFO)
        relaunch()

        // The note is back before the panel is looked for: while the vault opens there is no panel at all.
        expectText(text = OUTLINE_SHOWN, substring = true)
        expectNoText(text = NOTE_INFO)

        // The outline is beside the note, so its shortcut opens it and leaves the panel hidden.
        pressInWindow(shortcut = Mod + Shift + Key.O)
        expectInOutline(heading = "Ingredients")
        expectNoText(text = NOTE_INFO)
    }
}

private fun SuiteBuilder.narrowSidePanel() {
    automated(
        id = "1.9-07",
        title = "In a narrow window the side panel floats over the note, and the outline still opens",
        window = WindowSize(width = NARROW_WIDTH, height = NARROW_HEIGHT)
    ) {
        openPlaygroundNote(name = OUTLINE_NOTE, shownText = OUTLINE_SHOWN)
        expectNoText(text = NOTE_INFO)
        clickIcon(label = "Side panel")
        expectText(text = NOTE_INFO)
        clickIcon(label = "Side panel")
        expectNoText(text = NOTE_INFO)
        clickInOutline(heading = "Cooking")
        expectSelected(heading = "Cooking")
    }
}

private fun SuiteBuilder.outlineOfNewNote() {
    automated(id = "1.9-08", title = "A new note has no outline until a heading is typed") {
        openPlayground()
        pressInWindow(shortcut = Mod + Key.N)
        press(key = Key.Enter)
        expectNoOutline()
        typeInNoteBody(text = "# Hello")
        expectInOutline(heading = "Hello")
    }
}

private fun SuiteBuilder.outlineInMargin() {
    manual(id = "1.9-09", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)
        title(text = "El índice en el borde de la nota")

        steps(
            text =
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Abre " +
                "la nota Editor › Outline practice y desplázala despacio.\n3. Pasa el ratón " +
                "por las rayitas del borde derecho, haz clic en Serving y aleja el ratón."
        )

        expected(
            text =
            "En el borde derecho hay una rayita por encabezado, más corta cuanto más " +
                "profundo, sin quitarle ancho al texto; la del encabezado actual va en azul y " +
                "sigue al desplazarse. Al pasar el ratón se abre una tarjeta con los " +
                "encabezados sobre la nota; Serving lleva a ese encabezado y la tarjeta se " +
                "cierra al alejar el ratón."
        )
    }
}

private fun CaseScope.typeInNoteBody(text: String) {
    val body = hasSetTextAction() and hasContentDescription(value = "Note text")

    ui.waitUntil(timeoutMillis = 10_000) {
        ui.onAllNodes(matcher = body).fetchSemanticsNodes().isNotEmpty()
    }

    ui
        .onAllNodes(matcher = body)
        .onFirst()
        .apply {
            clickWhenStill()
            performTextInput(text = text)
        }
}

private fun CaseScope.expectSelected(heading: String) {
    showOutline()

    ui.waitUntil(timeoutMillis = 10_000) {
        ui
            .onAllNodes(
                matcher =
                isSelected() and hasAnyDescendant(matcher = hasText(text = heading))
            )
            .fetchSemanticsNodes()
            .isNotEmpty()
    }
}

// The label itself, not its row: rows are as wide as the outline, labels start further right the deeper they are.
private fun CaseScope.left(text: String): Float = ui
    .onAllNodes(matcher = inOutline(heading = text), useUnmergedTree = true)
    .onFirst()
    .fetchSemanticsNode()
    .boundsInRoot
    .left
