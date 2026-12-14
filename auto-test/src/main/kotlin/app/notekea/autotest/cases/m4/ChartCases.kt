package app.notekea.autotest.cases.m4

import app.notekea.autotest.cases.m1.FORMATTING
import app.notekea.autotest.cases.m1.FORMATTING_FILE
import app.notekea.autotest.cases.m1.FORMATTING_TEXT
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.cases.m1.openPlaygroundNote
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

/**
 * The cases of 4.10, charts (`MVP_SMOKE_TEST.md`): the Charts tab and a new chart, a chart added to a note; the
 * editor's gestures and a chart the chat makes are manual.
 */
fun SuiteBuilder.chartCases() {
    madeCharts()
    chartDelete()
    drawnCharts()
}

private fun SuiteBuilder.madeCharts() {
    automated(
        id = "4.10-01",
        title = "Charts on the rail invites to a first chart, and a shape clicked is saved"
    ) {
        openPlayground()
        clickIcon(label = "Charts")
        expectText(text = "Make your first chart")
        click(text = "New chart")
        type(text = "Orders")
        click(text = "Create")
        clickIcon(label = "Decision")
        expectFile(path = "$PLAYGROUND/charts/Orders.canvas", containing = "\"shape\":\"diamond\"")
    }

    automated(id = "4.10-02", title = "More › Chart adds an empty chart to the note, shown in it") {
        openPlaygroundNote(name = FORMATTING, shownText = FORMATTING_TEXT)
        clickIcon(label = "More")
        click(text = "Chart")
        type(text = "Flow")
        click(text = "Create")
        expectFile(path = FORMATTING_FILE, containing = "Flow.canvas]]")
    }
}

private fun SuiteBuilder.chartDelete() {
    automated(
        id = "4.10-05",
        title = "Delete on a chart's card says the notes that show it, and moves it to the trash"
    ) {
        openPlaygroundNote(name = FORMATTING, shownText = FORMATTING_TEXT)
        clickIcon(label = "More")
        click(text = "Chart")
        type(text = "Flow")
        click(text = "Create")
        expectFile(path = FORMATTING_FILE, containing = "Flow.canvas]]")
        clickIcon(label = "Charts")
        expectText(text = "In 1 note", substring = true)
        clickIcon(label = "Chart options")
        click(text = "Delete")
        expectText(text = FORMATTING, substring = true)
        click(text = "Delete chart")
        expectNoFile(path = "$PLAYGROUND/attachments/Flow.canvas")
    }
}

private fun SuiteBuilder.drawnCharts() {
    manual(id = "4.10-03", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)
        title(text = "El editor de charts: arrastrar, unir, escribir, color, tamaño y deshacer")

        steps(
            text =
            "1. Abre la Playground Vault, haz clic en Charts en la barra izquierda y en Nuevo chart.\n2. " +
                "Arrastra un Paso y una Decisión desde la paleta al lienzo.\n3. Haz clic en el Paso, arrastra su " +
                "punto derecho hasta la Decisión.\n4. Doble clic en cada caja y escribe; doble clic en la flecha y " +
                "escribe sí.\n5. Elige el Paso, dale un color y arrastra su esquina.\n6. Ctrl+Z dos veces y " +
                "Ctrl+Y una vez; Shift+arrastra un recuadro sobre las dos cajas y Ctrl+D."
        )

        expected(
            text =
            "Cada forma cae donde se suelta, con su contorno mientras se arrastra; la flecha une las cajas con su " +
                "etiqueta; el color tiñe la caja y la esquina la agranda en pasos de la cuadrícula; Deshacer " +
                "quita el tamaño y el color y Rehacer devuelve el color; Ctrl+D copia las dos cajas con su flecha."
        )
    }

    manual(id = "4.10-04", reason = ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title(text = "El chat construye un chart que se abre y se ve en una nota")

        steps(
            text =
            "1. Con un modelo de chat, pide: haz un diagrama de flujo de cómo atendemos un pedido: llega, " +
                "revisamos si pagó; si pagó lo enviamos, si no le recordamos el pago.\n2. Haz clic en Do it y " +
                "abre el chart que hizo.\n3. Escribe en una nota ![[ su nombre ]] con el .canvas."
        )

        expected(
            text =
            "La tarjeta muestra los pasos y las flechas que el chat escribió; el chart se abre con las cajas en " +
                "filas, la pregunta como rombo y las flechas con sí y no; la nota lo dibuja entero, y un clic lo abre."
        )
    }
}
