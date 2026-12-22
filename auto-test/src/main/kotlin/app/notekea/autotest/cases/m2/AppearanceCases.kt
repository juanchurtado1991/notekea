package app.notekea.autotest.cases.m2

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.WELCOME
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.relaunch
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

private const val OPEN_PLAYGROUND = "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba)."
private const val OPEN_APPEARANCE =
    "Haz clic en Ajustes (el engranaje abajo en la barra estrecha de la izquierda) y en Apariencia"
private const val THEME = "Forest"
private const val SELECTED_MILLIS = 10_000L

/** The cases of 2.12, color themes (`MVP_SMOKE_TEST.md`): Settings → Appearance's mode and themes. */
fun SuiteBuilder.appearanceCases() {
    keptChoice()
    startingChoice()
    themesLook()
    systemMode()
    reduceMotion()
    systemAccent()
}

private fun SuiteBuilder.systemAccent() {
    manual("2.12-06", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)
        title("Usar el color de acento del sistema")

        steps(
            "Solo en macOS y Windows; en Linux márcalo como Pasó.\n$OPEN_PLAYGROUND\n2. " +
                "$OPEN_APPEARANCE y activa Usar el color de acento del sistema.\n3. En los ajustes del " +
                "sistema elige otro color de acento (macOS: Ajustes del Sistema › Apariencia; Windows: " +
                "Configuración › Personalización › Colores), sal de Notekea y vuelve a abrirlo.\n4. Prueba " +
                "el amarillo y el gris, en modo claro y oscuro."
        )

        expected(
            "Los botones, los enlaces, la selección de la lista y el interruptor toman el color elegido " +
                "en el sistema, y todos los textos se siguen leyendo bien, también con amarillo o gris. " +
                "Al desactivarlo vuelve el color del tema."
        )
    }
}

private fun SuiteBuilder.keptChoice() {
    automated(
        "2.12-01",
        "A color theme and a mode chosen in Settings are kept after a relaunch"
    ) {
        openPlayground()
        clickIcon("Settings")
        click("Appearance")
        scrollTo(THEME)
        click(THEME)
        click("Dark")
        expectChosen(THEME)
        press(Key.Escape)
        relaunch()
        expectText(WELCOME)
        clickIcon("Settings")
        click("Appearance")
        expectChosen(THEME)
        expectChosen("Dark")
    }
}

private fun SuiteBuilder.startingChoice() {
    automated(
        "2.12-04",
        "Before anything is chosen Notekea is in Sky, following the system"
    ) {
        openPlayground()
        clickIcon("Settings")
        click("Appearance")
        expectChosen("Sky")
        expectChosen("System")
    }
}

private fun SuiteBuilder.reduceMotion() {
    manual("2.12-05", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("Reducir movimiento")

        steps(
            "$OPEN_PLAYGROUND\n2. $OPEN_APPEARANCE, marca Reducir movimiento y pulsa " +
                "Esc.\n3. Pulsa dos veces el atajo de la barra lateral (Ctrl+\\, Cmd+\\ en " +
                "macOS), abre una carpeta en Archivos y muestra y oculta el panel lateral " +
                "(Ctrl+Shift+\\).\n4. $OPEN_APPEARANCE, desmarca Reducir movimiento y repite el paso " +
                "3.\n5. Activa el ajuste del propio sistema (Reducir movimiento en macOS, " +
                "Efectos de animación desactivados en Windows, Animaciones desactivadas en " +
                "GNOME), vuelve a iniciar Notekea y repite el paso 3."
        )

        expected(
            "En el paso 3 todo cambia al instante, nada se desliza ni se desvanece. En el " +
                "paso 4 los paneles se deslizan y las filas se desvanecen como siempre. En el " +
                "paso 5 vuelven a cambiar al instante, con la casilla de Ajustes desmarcada; en " +
                "los escritorios Linux que no comparten este ajuste se deslizan."
        )
    }
}

private fun SuiteBuilder.themesLook() {
    manual("2.12-02", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("Todos los temas de color en claro y oscuro")

        steps(
            "$OPEN_PLAYGROUND\n2. $OPEN_APPEARANCE.\n3. En Modo haz clic en Claro, luego en " +
                "la tarjeta de cada tema, y mira la ventana detrás del diálogo.\n4. En Modo haz " +
                "clic en Oscuro y vuelve a hacer clic en cada tarjeta.\n5. Pulsa Tab hasta que " +
                "una tarjeta tenga un anillo alrededor y pulsa Enter.\n6. Vuelve a elegir Azul " +
                "Workspace y Sistema."
        )

        expected(
            "Cada clic cambia toda la ventana al instante a los colores de la tarjeta. En " +
                "cada tema la lista de la izquierda y las pestañas tienen un tono propio, " +
                "distinto del de la nota, y los botones, los enlaces y la fila elegida llevan el " +
                "color del tema. Todos los textos se siguen leyendo fácilmente. La tarjeta elegida tiene borde y " +
                "una " +
                "marca. Enter elige la tarjeta con el anillo, como un clic."
        )
    }
}

private fun SuiteBuilder.systemMode() {
    manual("2.12-03", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)
        title("Sistema sigue el modo claro u oscuro de la computadora")

        steps(
            "$OPEN_PLAYGROUND\n2. $OPEN_APPEARANCE y elige un tema que no sea " +
                "Cielo.\n3. Con Modo en Sistema, cambia tu computadora entre modo claro y " +
                "oscuro.\n4. Haz clic en Claro en Modo y vuelve a cambiar tu computadora.\n5. " +
                "Vuelve a elegir Cielo y Sistema, y deja tu computadora como estaba."
        )

        expected(
            "En Sistema, Notekea se pone claro u oscuro con la computadora, en el tema " +
                "elegido. En Claro se queda claro haga lo que haga la computadora."
        )
    }
}

/** Waits until the card or segment showing [text] is the chosen one. */
private fun CaseScope.expectChosen(text: String) {
    ui.waitUntil(timeoutMillis = SELECTED_MILLIS) {
        ui
            .onAllNodes(
                isSelected() and
                    (hasText(text = text) or hasAnyDescendant(hasText(text)))
            ).fetchSemanticsNodes()
            .isNotEmpty()
    }
}
