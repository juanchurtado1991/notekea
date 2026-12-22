package app.notekea.autotest.cases.m4

import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

// Its links are listed by their note's path: a name that sorts first keeps its card first, the one clicked.
private const val SAUCE_NOTE = "0 Arepas sauce.md"
private const val MISSING = "[[Hogao]] doesn't exist yet"
private const val GRANDMA = "Abuela Rosa"
private const val VISIT_NOTE = "0 Visita.md"

/**
 * The cases of 4.11, suggestions and tips (`MVP_SMOKE_TEST.md`): a link to a missing note found and its note made,
 * a name written without a link linked, and Settings → Suggestions; the rail's dot, Move to today, a tip's Try it
 * and what the model suggests are manual.
 */
fun SuiteBuilder.suggestionCases() {
    automated(
        "4.11-01",
        "Suggestions finds a link to a note that doesn't exist, and Create the note makes it"
    ) {
        openPlayground()
        Files.writeString(file("$PLAYGROUND/$SAUCE_NOTE"), "# Arepas sauce\n\nServe with [[Hogao]].\n")
        clickIcon("Suggestions")
        expectText("For your notes")
        expectText(MISSING)
        click("Create the note")
        expectNoText(MISSING)
    }

    automated(
        "4.11-02",
        "Settings › Suggestions turns each kind and the tips on or off"
    ) {
        openPlayground()
        clickIcon("Settings")
        click("Suggestions")
        expectText("Links to notes that don't exist")
        expectText("Show tips")
        expectText("Show the tips again")
    }

    automated(
        "4.11-04",
        "Suggestions finds a note's name written without a link, and Link them links it"
    ) {
        openPlayground()
        Files.writeString(file("$PLAYGROUND/$GRANDMA.md"), "# $GRANDMA\n\nMy grandmother.\n")
        Files.writeString(file("$PLAYGROUND/$VISIT_NOTE"), "# Visita\n\nVisitamos a la $GRANDMA el domingo.\n")
        clickIcon("Suggestions")
        // Below the tip and the other cards, found in the same look: the grid draws a card once it is scrolled to.
        expectText("Not now")
        scrollTo("Names written without a link")
        expectText("Names written without a link")
        click("Link them")
        expectFile("$PLAYGROUND/$VISIT_NOTE", containing = "[[$GRANDMA]]")
    }

    manual("4.11-03", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("El punto de Sugerencias, Mover a hoy y el Probar de un consejo")

        steps(
            "1. En la Playground Vault, crea Journal/ con la nota diaria de hace dos días y escribe en ella " +
                "- [ ] Llamar al plomero.\n2. Mira el botón de Sugerencias en la barra izquierda y ábrelo.\n" +
                "3. Haz clic en Mover a hoy.\n4. En Conoce Notekea, haz clic en Probar, y luego haz lo que enseña."
        )

        expected(
            "Un punto pequeño aparece en el botón (nunca un número) y se va al abrir la pestaña; la tarjeta dice " +
                "la nota y la línea; Mover a hoy pasa la tarea al final de la nota de hoy y la quita de la " +
                "vieja; " +
                "Probar abre lo que el consejo enseña y, al usarlo, el consejo se va y el contador sube."
        )
    }

    manual("4.11-05", ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title("Lo que el modelo sugiere: la carpeta de una nota y un dato dicho distinto")

        steps(
            "1. Con el modelo mediano, crea en la raíz de la Playground Vault una nota con una receta, y otra " +
                "nota Flat con \"The rent is 1350 euros a month\".\n2. En una tercera nota escribe \"Rent for " +
                "[[Flat]] is 1200 euros a month\".\n3. Abre Sugerencias y espera.\n4. Haz lo mismo con el modelo " +
                "pequeño."
        )

        expected(
            "Con el mediano, una tarjeta dice la carpeta de la receta (Moverla la mueve, sus enlaces al día) y " +
                "otra que el dato se dice distinto en Flat (Compararlas abre las dos lado a lado). Con el " +
                "pequeño " +
                "ninguna de las dos aparece."
        )
    }
}
