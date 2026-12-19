package app.notekea.autotest.cases.m2

import app.notekea.autotest.cases.m1.SAMPLE
import app.notekea.autotest.cases.m1.scrollNoteTo
import app.notekea.autotest.openNote
import app.notekea.autotest.openVault
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

private const val AREPAS = "Arepas"
private const val AREPAS_TEXT = "pre-cooked corn flour"
private const val TASKS_LINE = "Buy flour for the arepas"
private const val OPEN_AREPAS =
    "1. En Notekea, abre la Sample Vault (mira DATOS DE PRUEBA arriba) y espera a que la barra de abajo " +
        "diga \"41 notas listas para buscar\".\n2. Abre Recipes/Arepas y mira Conexiones en el panel de la derecha."

/** The cases of 2.5, backlinks (`MVP_SMOKE_TEST.md`): "Linked from" and "Mentioned without a link" at the note's foot. */
fun SuiteBuilder.backlinksCases() {
    linkedMentions()
    linkUnlinked()
    connectionsLook()
    rightClickMenus()
}

private fun SuiteBuilder.linkedMentions() {
    automated(
        id = "2.5-01",
        title = "Linked from lists the notes that link to the open one, embeds and headings too"
    ) {
        openVault(name = SAMPLE, shownText = "Recipes")
        openNote(name = AREPAS, shownText = AREPAS_TEXT)
        scrollNoteTo(text = LINKED_FROM)
        // Weekly menu links to Arepas and embeds its ^dough block; Embeds embeds its Ingredients heading.
        expectText(text = "Recipes · 2 mentions")
        expectText(text = "Arepas#Ingredients", substring = true)
        expectText(text = "Best next to Arepas", substring = true)
    }
}

private fun SuiteBuilder.linkUnlinked() {
    automated(
        id = "2.5-02",
        title = "Link turns a plain mention into a link, and it moves to Linked from"
    ) {
        openVault(name = SAMPLE, shownText = "Recipes")

        openNote(name = AREPAS, shownText = AREPAS_TEXT)

        scrollNoteTo(text = MENTIONED)

        expectText(text = TASKS_LINE, substring = true)

        click(text = "Link")

        expectFile(
            path = "$SAMPLE/Guides/Tasks.md",
            containing = "Buy flour for the [[Arepas|arepas]]"
        )

        scrollNoteTo(text = LINKED_FROM)

        expectText(text = "Buy flour for the arepas", substring = true)
    }
}

private fun SuiteBuilder.rightClickMenus() {
    manual(id = "2.5-04", reason = ManualReason.EYES) {
        prepare(SAMPLE)

        title(
            text =
            "Un clic derecho ofrece un menú en filas, encabezados, tarjetas y bóvedas " +
                "recientes"
        )

        steps(
            text =
            "$OPEN_AREPAS\n3. En Linked from, haz clic derecho en una fila.\n4. Haz " +
                "clic derecho en un encabezado del Índice.\n5. Haz clic en la carpeta Recipes en " +
                "el árbol para abrir su pestaña, y haz clic derecho en una tarjeta.\n6. Cierra " +
                "la bóveda y haz clic derecho en una bóveda reciente."
        )

        expected(
            text =
            "La fila ofrece Abrir y Abrir al lado; el encabezado, Ir al encabezado; la " +
                "tarjeta, Agregar a marcadores, Renombrar, Mostrar en Archivos y Eliminar; y la " +
                "bóveda reciente, Abrir bóveda y Quitar."
        )
    }
}

private fun SuiteBuilder.connectionsLook() {
    manual(id = "2.5-03", reason = ManualReason.EYES) {
        prepare(SAMPLE)
        title(text = "Las conexiones al pie de la nota se leen bien, y una mención se abre donde está")

        steps(
            text =
            "$OPEN_AREPAS\n3. Mira Linked from, Mentioned without a link y Related.\n4. En " +
                "Linked from, haz clic en la fila Weekly menu; vuelve a Arepas y, en otra fila, " +
                "haz clic en Abrir al lado (aparece bajo el puntero)."
        )

        expected(
            text =
            "Bajo la última línea de la nota, cada sección dice cuántas notas contiene y una " +
                "sección sin notas no aparece; cada fila muestra la nota, su carpeta y la línea " +
                "que nombra Arepas con el nombre resaltado, sin marcas de Markdown. Hacer clic en " +
                "Weekly menu la abre con la mención seleccionada y a la vista; Abrir al lado " +
                "divide el editor. El panel de la derecha ya no tiene Conexiones."
        )
    }
}

private const val LINKED_FROM = "Linked from"
private const val MENTIONED = "Mentioned without a link"
