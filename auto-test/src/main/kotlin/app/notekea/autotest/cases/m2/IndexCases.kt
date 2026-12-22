package app.notekea.autotest.cases.m2

import app.notekea.autotest.cases.m1.SAMPLE
import app.notekea.autotest.openNote
import app.notekea.autotest.openVault
import app.notekea.autotest.typeAtEnd
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

private const val GHOST = "Ghost Serializer"

// The 40 notes and Assets/Weekly menu.pdf, which 4.5 reads as a document.
private const val SAMPLE_READY = "41 notes ready to search"
private const val GHOST_READY = "371 notas listas para buscar"
private const val OPEN_GHOST = "1. En Notekea, abre la bóveda Ghost Serializer (mira DATOS DE PRUEBA arriba)."

/** The cases of 2.3, the hybrid index (`MVP_SMOKE_TEST.md`): the index follows the vault's notes. */
fun SuiteBuilder.indexCases() {
    vaultReady()
    editedNote()
    resumes()
    noticeAndDetails()
}

private fun SuiteBuilder.vaultReady() {
    automated("2.3-01", "A vault's notes are indexed when it opens") {
        openVault(SAMPLE, "Recipes")
        expectText(SAMPLE_READY)
    }
}

private fun SuiteBuilder.editedNote() {
    automated("2.3-02", "An edited note is indexed again within seconds") {
        openVault(SAMPLE, "Recipes")
        expectText(SAMPLE_READY)
        openNote("Arepas", "pre-cooked corn flour")
        typeAtEnd("pre-cooked corn flour", "\nA pinch of salt.")
        expectText("Saved")
        expectText(SAMPLE_READY)
        click(SAMPLE_READY)
        expectText("Just now")
    }
}

private fun SuiteBuilder.resumes() {
    manual("2.3-03", ManualReason.PACKAGED) {
        prepare(GHOST)
        title("La indexación continúa después de cerrar Notekea a la mitad")

        steps(
            "$OPEN_GHOST\n2. Mientras la barra de abajo dice Indexando, haz clic en ella y " +
                "anota cuántas notas van (\"120 de 371 notas\").\n3. Cierra Notekea antes de que " +
                "termine, ábrelo de nuevo y vuelve a hacer clic en Indexando."
        )

        expected(
            "Sigue desde las notas que ya tenía: la cuenta y el porcentaje no vuelven a " +
                "empezar desde 0, y termina con \"$GHOST_READY\"."
        )
    }
}

private fun SuiteBuilder.noticeAndDetails() {
    manual("2.3-04", ManualReason.EYES) {
        prepare(GHOST)
        title("El aviso de la primera indexación y los detalles del índice")

        steps(
            "$OPEN_GHOST\n2. Mira la parte de arriba de la ventana y haz clic en Descartar " +
                "en el aviso que hay ahí.\n3. Haz clic en Indexando en la barra de abajo y mira " +
                "la tarjeta que se abre.\n4. Cuando diga \"$GHOST_READY\", haz clic en ella y " +
                "luego en Reconstruir el índice."
        )

        expected(
            "Un aviso dice que Notekea está leyendo tus notas y que puedes seguir " +
                "escribiendo; Descartar lo oculta. La tarjeta muestra una barra, cuántas notas " +
                "de 371 y cuánto falta aproximadamente; la barra de abajo muestra el porcentaje " +
                "con un anillo pequeño. Reconstruir el índice empieza de nuevo desde 0 % y " +
                "termina lista otra vez."
        )
    }
}
