package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.notekea
import app.notekea.autotest.openNote
import app.notekea.autotest.pressInWindow
import com.testbuddy.CaseFailure
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder

private const val READ_MODE = "Read mode"
private const val RAW_BOLD = "Some **bold**"

// A drawn task has the room of its box, but not the dash it is written with.
private const val DRAWN_TASK = "[ ] A task to do"
private const val APP_LINK = "zotero://select/library"
private const val APP_LINK_WORDS = "reference library"
private const val LINK_QUESTION = "Open this link in another app?"
private const val OPEN_READ_MODE =
    "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Abre la nota Editor › Read mode."

/** The editor cases that show a note: how it looks, finding in it, Source and its links. */
fun SuiteBuilder.editorViewCases() {
    editLook()
    findInNote()
    sourceAndBack()
    noteLinks()
    linksOfOtherApps()
    readingLook()
    createdKept()
}

private fun SuiteBuilder.editLook() {
    manual("1.5-08", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("La línea donde está el cursor muestra sus signos de Markdown")

        steps(
            "$OPEN_READ_MODE\n3. Haz clic en las palabras Some bold de la nota y mira esa " +
                "línea y las demás.\n4. Haz clic en Fuente (</>) al final de la barra de " +
                "herramientas, mira, y haz clic de nuevo."
        )

        expected(
            "La línea en la que hiciste clic muestra sus signos de Markdown (**, *, `, #) " +
                "atenuados, con la negrita y la cursiva como tales, y la barra de herramientas " +
                "marca Negrita (B) en azul mientras el cursor está en la palabra en negrita; las " +
                "demás líneas se quedan como se leen. Fuente muestra toda la nota tal como está " +
                "escrita, con los signos atenuados, los enlaces y etiquetas en azul y el código " +
                "sobre fondo sombreado; el segundo clic dibuja la nota de nuevo."
        )
    }
}

private fun SuiteBuilder.findInNote() {
    automated("1.5-09", "Finding in a note") {
        openPlaygroundNote(READ_MODE, RAW_BOLD)
        press(Mod + Key.F)
        type("arepas")
        expectText("1 of 2")
        press(Key.Enter)
        expectText("2 of 2")
        press(Key.Enter)
        expectText("1 of 2")
        press(Shift + Key.Enter)
        expectText("2 of 2")
        press(Key.Escape)
        expectNoText("2 of 2")
    }
}

private fun SuiteBuilder.sourceAndBack() {
    automated(
        "1.5-10",
        "Source shows the note as written, and its button draws it again"
    ) {
        openPlaygroundNote(READ_MODE, RAW_BOLD)

        // A task drawn in a block the cursor is not in is a text of its own; as written it is part of the note's.
        expectText(DRAWN_TASK)
        pressInWindow(Mod + Key.E)
        expectNoText(DRAWN_TASK)
        clickIcon("Source: the note as written")
        expectText(DRAWN_TASK)
    }
}

private fun SuiteBuilder.noteLinks() {
    automated("1.5-11", "Links open notes, make missing ones and open the web") {
        openPlaygroundNote(READ_MODE, RAW_BOLD)

        // In the cursor's block the words are the editor's text, not links.
        cursorToNoteStart()

        clickWords("Arepas")

        expectText("2 cups pre-cooked white corn flour", true)

        openNote(READ_MODE, "A finished task")

        clickWords("the coffee")

        expectText("Half strong coffee", true)

        openNote(READ_MODE, "A finished task")

        clickWords("A note that does not exist yet")
        expectFile("$PLAYGROUND/A note that does not exist yet.md")

        openNote(READ_MODE, "A finished task")

        clickWords("in a new folder")
        expectFile("$PLAYGROUND/Drafts/A note in a folder.md")

        openNote(READ_MODE, "A finished task")

        clickWords("Pasta e fagioli")
        expectText("Pasta e fagioli")

        openNote(READ_MODE, "A finished task")

        clickWords("the web")

        ui.waitUntil(timeoutMillis = waitMillis) {
            "https://example.com" in notekea().linkOpener.opened
        }

        val codeLink = "not a link inside code"

        if (notekea().linkOpener.opened.any {
                codeLink in it
            }
        ) {
            throw CaseFailure("expected no link inside code")
        }
    }
}

private fun SuiteBuilder.linksOfOtherApps() {
    automated("1.5-17", "A link of another app asks first, and one to a file of the computer is refused") {
        openPlaygroundNote(LINKS_OUT, LINKS_OUT_SHOWN)
        cursorToNoteStart()

        clickWords(APP_LINK_WORDS)
        expectText(LINK_QUESTION)
        expectText(APP_LINK, true)
        click("Cancel")
        expectNoText(LINK_QUESTION)

        if (notekea().linkOpener.opened.isNotEmpty()) {
            throw CaseFailure("expected Cancel to open nothing, it opened the link")
        }

        clickWords(APP_LINK_WORDS)
        expectText(LINK_QUESTION)
        click("Open")

        waitFor("expected Open to open $APP_LINK, it did not") {
            notekea().linkOpener.opened == listOf(APP_LINK)
        }

        clickWords("the computer's file")
        expectText("Notekea does not open links to files or programs on this computer.", true)

        if (notekea().linkOpener.opened.size > 1) {
            throw CaseFailure("expected the link to a file refused, it was opened")
        }
    }
}

private fun SuiteBuilder.readingLook() {
    manual("1.5-12", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("Cómo se lee una nota")
        steps("$OPEN_READ_MODE\n3. Mira la nota sin hacer clic en su texto.")

        expected(
            "Los encabezados, las listas, las casillas y la cita se dibujan como tales, y " +
                "los dos bloques de código se colorean según su lenguaje (Kotlin y Python)."
        )
    }
}

private fun SuiteBuilder.createdKept() {
    manual("1.5-13", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)
        title("Guardar una nota conserva la fecha en que se creó")

        steps(
            "$OPEN_READ_MODE\n3. Pasa el ratón por la línea bajo el título y mira " +
                "Created.\n4. Escribe una palabra en la nota, espera a que diga Guardado, luego " +
                "abre otra nota y vuelve."
        )

        expected(
            "En Windows y macOS, Creada muestra la misma fecha y hora que antes. Linux no " +
                "puede conservarla, así que este caso no aplica ahí."
        )
    }
}
