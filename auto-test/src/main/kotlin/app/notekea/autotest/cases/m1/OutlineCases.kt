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
import app.notekea.autotest.expectNoSidePanel
import app.notekea.autotest.expectSidePanel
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
    automated("1.9-01", "The outline lists the headings, nested, and only headings") {
        openPlaygroundNote(OUTLINE_NOTE, OUTLINE_SHOWN)

        listOf(
            "Ingredients",
            "For the filling and the shopping list",
            "Steps",
            "Tip: resting the dough",
            "Cooking"
        ).forEach { expectInOutline(it) }

        listOf("Not headings", "Serving", "Last section").forEach { expectInOutline(it) }

        expectNoText("#recipe")
        expectNoText("a comment inside a code block")

        val isNested =
            left("Ingredients") < left("For the filling and the shopping list") &&
                left("Tip: resting the dough") == left("Cooking") &&
                left("Serving") < left("Steps")

        if (!isNested) throw CaseFailure("expected the headings indented by their level")
    }
}

private fun SuiteBuilder.outlineClick() {
    automated("1.9-02", "Clicking a heading goes there, ready to type") {
        openPlaygroundNote(OUTLINE_NOTE, OUTLINE_SHOWN)
        clickInOutline("Steps")
        type(" today")
        expectFile(OUTLINE_FILE, containing = "## Steps today")
        expectText("Steps today")
        clickInOutline("Cooking")
        expectSelected("Cooking")
    }
}

private fun SuiteBuilder.outlineHighlight() {
    automated("1.9-03", "The last heading stays highlighted after a click") {
        openPlaygroundNote(OUTLINE_NOTE, OUTLINE_SHOWN)
        clickInOutline("Last section")
        expectSelected("Last section")
    }
}

private fun SuiteBuilder.outlineInSource() {
    automated("1.9-04", "The outline works in Source too") {
        openPlaygroundNote(OUTLINE_NOTE, OUTLINE_SHOWN)
        pressInWindow(Mod + Key.E)
        clickInOutline("Serving")
        expectSelected("Serving")
    }
}

// Manual because, in an automated case, Mod+Shift+O does not move the keyboard from the note to the outline, while it
// does in the app (checked by the developer, 2026-10-29).
private fun SuiteBuilder.outlineKeyboard() {
    manual("1.9-05", ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title("El índice con el teclado")

        steps(
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Abre " +
                "la nota Editor › Outline practice y haz clic en su texto.\n3. Pulsa " +
                "Ctrl+Shift+O (Cmd+Shift+O en macOS), luego dos veces la flecha abajo y Enter, y " +
                "escribe x.\n4. Pulsa de nuevo Ctrl+Shift+O (Cmd+Shift+O), luego Esc, y escribe " +
                "y.\n5. Deshaz las dos letras con Ctrl+Z (Cmd+Z)."
        )

        expected(
            "Ctrl+Shift+O abre el índice sobre la nota, donde están las rayitas de su borde " +
                "derecho, con un anillo en el encabezado resaltado, y las flechas lo mueven; Enter va a ese " +
                "encabezado y la x se escribe al final de su " +
                "línea. Después de Esc el teclado vuelve a la nota y la y se escribe donde " +
                "estaba el cursor."
        )
    }
}

private fun SuiteBuilder.sidePanelHides() {
    automated("1.9-06", "The side panel hides and shows, and stays as it was left") {
        openPlaygroundNote(OUTLINE_NOTE, OUTLINE_SHOWN)
        clickIcon("Minimize side panel")
        expectNoSidePanel()
        clickIcon("Side panel")
        expectSidePanel()
        press(Mod + Shift + Key.Backslash)
        expectNoSidePanel()
        relaunch()

        // The note is back before the panel is looked for: while the vault opens there is no panel at all.
        expectText(OUTLINE_SHOWN, true)
        expectNoSidePanel()

        // The outline is beside the note, so its shortcut opens it and leaves the panel hidden.
        pressInWindow(Mod + Shift + Key.O)
        expectInOutline("Ingredients")
        expectNoSidePanel()
    }
}

private fun SuiteBuilder.narrowSidePanel() {
    automated(
        "1.9-07",
        "In a narrow window the side panel floats over the note, and the outline still opens",
        window = WindowSize(NARROW_WIDTH, NARROW_HEIGHT)
    ) {
        openPlaygroundNote(OUTLINE_NOTE, OUTLINE_SHOWN)
        expectNoSidePanel()
        clickIcon("Side panel")
        expectSidePanel()
        clickIcon("Side panel")
        expectNoSidePanel()
        clickInOutline("Cooking")
        expectSelected("Cooking")
    }
}

private fun SuiteBuilder.outlineOfNewNote() {
    automated("1.9-08", "A new note has no outline until a heading is typed") {
        openPlayground()
        pressInWindow(Mod + Key.N)
        press(Key.Enter)
        expectNoOutline()
        typeInNoteBody("# Hello")
        expectInOutline("Hello")
    }
}

private fun SuiteBuilder.outlineInMargin() {
    manual("1.9-09", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("El índice en el borde de la nota")

        steps(
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Abre " +
                "la nota Editor › Outline practice y desplázala despacio.\n3. Pasa el ratón " +
                "por las rayitas del borde derecho, haz clic en Serving y aleja el ratón."
        )

        expected(
            "En el borde derecho hay una rayita por encabezado, más corta cuanto más " +
                "profundo, sin quitarle ancho al texto; la del encabezado actual va en azul y " +
                "sigue al desplazarse. Al pasar el ratón se abre una tarjeta con los " +
                "encabezados sobre la nota; Serving lleva a ese encabezado y la tarjeta se " +
                "cierra al alejar el ratón."
        )
    }
}

private fun CaseScope.typeInNoteBody(text: String) {
    val body = hasSetTextAction() and hasContentDescription("Note text")

    ui.waitUntil(timeoutMillis = 10_000) {
        ui.onAllNodes(body).fetchSemanticsNodes().isNotEmpty()
    }

    ui
        .onAllNodes(matcher = body)
        .onFirst()
        .apply {
            clickWhenStill()
            performTextInput(text)
        }
}

private fun CaseScope.expectSelected(heading: String) {
    showOutline()

    ui.waitUntil(timeoutMillis = 10_000) {
        ui
            .onAllNodes(
                isSelected() and hasAnyDescendant(hasText(heading))
            ).fetchSemanticsNodes()
            .isNotEmpty()
    }
}

// The label itself, not its row: rows are as wide as the outline, labels start further right the deeper they are.
private fun CaseScope.left(text: String): Float = ui
    .onAllNodes(inOutline(text), true)
    .onFirst()
    .fetchSemanticsNode()
    .boundsInRoot
    .left
