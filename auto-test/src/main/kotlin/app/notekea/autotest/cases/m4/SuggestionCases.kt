package app.notekea.autotest.cases.m4

import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

// Its links are listed by their note's path: a name that sorts first keeps its card first, the one clicked.
private const val SAUCE_NOTE = "0 Arepas sauce.md"
private const val MISSING = "[[Hogao]] doesn't exist yet"

/**
 * The cases of 4.11, suggestions and tips (`MVP_SMOKE_TEST.md`): a link to a missing note found and its note made,
 * and Settings → Suggestions; the rail's dot, Move to today and a tip's Try it are manual.
 */
fun SuiteBuilder.suggestionCases() {
    automated(
        id = "4.11-01",
        title = "Suggestions finds a link to a note that doesn't exist, and Create the note makes it"
    ) {
        openPlayground()
        Files.writeString(file(path = "$PLAYGROUND/$SAUCE_NOTE"), "# Arepas sauce\n\nServe with [[Hogao]].\n")
        clickIcon(label = "Suggestions")
        expectText(text = "For your notes")
        expectText(text = MISSING)
        click(text = "Create the note")
        expectNoText(text = MISSING)
    }

    automated(
        id = "4.11-02",
        title = "Settings › Suggestions turns each kind and the tips on or off"
    ) {
        openPlayground()
        clickIcon(label = "Settings")
        click(text = "Suggestions")
        expectText(text = "Links to notes that don't exist")
        expectText(text = "Show tips")
        expectText(text = "Show the tips again")
    }

    manual(id = "4.11-03", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)
        title(text = "El punto de Sugerencias, Mover a hoy y el Probar de un consejo")

        steps(
            text =
            "1. En la Playground Vault, crea Journal/ con la nota diaria de hace dos días y escribe en ella " +
                "- [ ] Llamar al plomero.\n2. Mira el botón de Sugerencias en la barra izquierda y ábrelo.\n" +
                "3. Haz clic en Mover a hoy.\n4. En Conoce Notekea, haz clic en Probar, y luego haz lo que enseña."
        )

        expected(
            text =
            "Un punto pequeño aparece en el botón (nunca un número) y se va al abrir la pestaña; la tarjeta dice " +
                "la nota y la línea; Mover a hoy pasa la tarea al final de la nota de hoy y la quita de la vieja; " +
                "Probar abre lo que el consejo enseña y, al usarlo, el consejo se va y el contador sube."
        )
    }
}
