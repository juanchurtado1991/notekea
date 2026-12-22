package app.notekea.autotest.cases.m2

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.cases.m1.SAMPLE
import app.notekea.autotest.cases.m1.openSample
import app.notekea.autotest.expectLineSelected
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.waitForResult
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder

private const val REST_LINE = "Mix the flour, the water and the salt, then let it rest five minutes. ^dough"
private const val HOT_PAN_LINE = "Shape discs and cook them on a hot pan, five minutes a side."
private const val OPEN_SEARCH =
    "1. En Notekea, abre la Sample Vault (mira DATOS DE PRUEBA arriba) y espera a que la barra de abajo " +
        "diga \"41 notas listas para buscar\".\n2. Pulsa Ctrl+Shift+F (Cmd+Shift+F en macOS)."

/** The cases of 2.6, hybrid search (`MVP_SMOKE_TEST.md`): the palette's Content tab by meaning and keywords. */
fun SuiteBuilder.hybridSearchCases() {
    passageRows()
    byMeaning()
    nothingClose()
    exactWordsNotice()
}

private fun SuiteBuilder.passageRows() {
    automated(
        "2.6-01",
        "A search result names its heading and opens the note at the passage"
    ) {
        openSample()
        pressInWindow(Mod + Shift + Key.F)
        type("rest five minutes")
        waitForResult("Arepas")
        expectText("Recipes › Steps", true)
        press(Key.Enter)
        expectPassageSelected()
        pressInWindow(Mod + Shift + Key.F)
        type("cook them on a hot pan")
        waitForResult("Arepas")
        press(Key.Enter)
        expectNoText("Search the text of your notes")
        expectLineSelected(HOT_PAN_LINE)
    }
}

private fun CaseScope.expectPassageSelected() = expectLineSelected(REST_LINE)

private fun SuiteBuilder.byMeaning() {
    manual("2.6-02", ManualReason.EYES) {
        prepare(SAMPLE)

        title(
            "Una búsqueda por significado encuentra una nota sin sus palabras, también en " +
                "otro idioma"
        )

        steps(
            "$OPEN_SEARCH\n3. Escribe: cómo hacer la masa\n4. Bórralo y escribe: trip to " +
                "Portugal"
        )

        expected(
            "La primera búsqueda muestra Arepas cerca de arriba con una línea sobre su masa, " +
                "aunque la nota no tiene ninguna de esas palabras. La segunda muestra primero " +
                "Trip to Lisbon."
        )
    }
}

private fun SuiteBuilder.nothingClose() {
    manual("2.6-03", ManualReason.EYES) {
        prepare(SAMPLE)

        title(
            "Una búsqueda sin nada cercano no encuentra nada, en lugar de las notas más " +
                "cercanas"
        )

        steps(
            "$OPEN_SEARCH\n3. Escribe: football match results\n4. Bórralo y escribe: " +
                "football in the park"
        )

        expected("La paleta dice \"Ninguna nota coincide\" las dos veces.")
    }
}

private fun SuiteBuilder.exactWordsNotice() {
    manual("2.6-04", ManualReason.EYES) {
        prepare(SAMPLE)
        title("Mientras el índice no está listo, la búsqueda sigue funcionando y lo dice")

        steps(
            "$OPEN_SEARCH\n3. Pulsa Esc, haz clic en el estado del índice en la barra de " +
                "abajo y elige Reconstruir el índice.\n4. Mientras corre, pulsa Ctrl+Shift+F " +
                "(Cmd+Shift+F en macOS) y escribe: tomato"
        )

        expected(
            "Se muestran las notas con la palabra tomato, con \"Solo se muestran palabras " +
                "exactas hasta que tus notas estén listas para buscar.\" debajo. Cuando la barra " +
                "dice que las notas están listas, la línea desaparece."
        )
    }
}
