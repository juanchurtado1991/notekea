package app.notekea.autotest.cases.m3

import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.notekea
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

private const val OPEN_AI_MODEL =
    "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Haz clic en Ajustes (el " +
        "engranaje abajo en la barra estrecha de la izquierda) y luego en Modelo de IA en la lista de la izquierda."

fun SuiteBuilder.modelManagerCases() {
    recommendedSize()
    tooSmall()
    startPauseAndCancel()
    downloadAndResume()
    cancelAndDelete()
    droppedConnection()
}

private fun SuiteBuilder.recommendedSize() {
    automated("3.1-01", "Settings → AI model recommends a size, with the others folded under it") {
        openPlayground()
        clickIcon("Settings")
        click("AI model")
        expectText("Recommended")
        expectText("Other sizes")
        click("Other sizes")
        expectText("Compact · Gemma 4 12B · 3 bits")
        expectText("Standard · Gemma 4 12B")
        click("For powerful computers")
        expectText("Large · Gemma 4 26B A4B")
        expectText("Largest · Gemma 4 31B")
    }
}

private fun SuiteBuilder.tooSmall() {
    automated(
        "3.1-06",
        "A computer the chat does not fit is told how much memory it needs, and is offered no download"
    ) {
        openPlayground()
        notekea().useSmallComputer()
        clickIcon("Settings")
        click("AI model")
        expectText("The chat needs 16 GB of memory and this computer has 8 GB", true)
        click("Other sizes")
        expectText("Compact · Gemma 4 12B · 3 bits")
        expectNoText("Download")
    }
}

private fun SuiteBuilder.startPauseAndCancel() {
    automated("3.1-05", "A download shows its progress, pauses and is cancelled, leaving nothing behind") {
        openPlayground()
        clickIcon("Settings")
        click("AI model")
        click("Download")
        expectText("Pause")
        expectText(" GB of ", true)
        click("Pause")
        expectText("Paused · ", true)
        expectText("Resume")
        click("Cancel")
        expectText("Download")
        expectNoText("Resume")
    }
}

private fun SuiteBuilder.downloadAndResume() {
    manual("3.1-02", ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title("El modelo recomendado se descarga, se pausa, se reanuda y queda en uso")

        steps(
            "$OPEN_AI_MODEL\n3. Haz clic en Descargar en la tarjeta marcada como " +
                "Recomendado.\n4. Cuando la barra pase de un cuarto, haz clic en Pausar, pulsa " +
                "Esc para cerrar Ajustes y vuelve a abrir Modelo de IA.\n5. Haz clic en Reanudar " +
                "y espera a que termine la descarga (de unos minutos a media hora, según la " +
                "conexión)."
        )

        expected(
            "La barra crece con los gigabytes descargados del total y la velocidad (por " +
                "ejemplo 1.9 GB de 3.2 GB · 24.5 MB/s). En el paso 4 se queda en pausa donde " +
                "estaba, también después de cerrar Ajustes. En el paso 5 sigue desde ahí, no " +
                "desde el principio, muestra Revisando el archivo… un momento, y luego la " +
                "tarjeta dice En uso, con Eliminar al lado."
        )
    }
}

private fun SuiteBuilder.cancelAndDelete() {
    manual("3.1-03", ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title("Eliminar un modelo pregunta primero y libera el espacio")

        steps(
            "$OPEN_AI_MODEL\n3. En el modelo en uso (descarga uno primero si ninguno dice En " +
                "uso), haz clic en Eliminar y luego en Cancelar en la pregunta.\n4. Haz clic de " +
                "nuevo en Eliminar y confirma con Eliminar."
        )

        expected(
            "El paso 3 conserva el modelo. El paso 4 lo elimina: la tarjeta vuelve a mostrar " +
                "Descargar y ningún tamaño dice En uso."
        )
    }
}

private fun SuiteBuilder.droppedConnection() {
    manual("3.1-04", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)

        title(
            "Si se cae la conexión, la descarga se detiene y luego sigue desde donde se " +
                "detuvo"
        )

        steps(
            "$OPEN_AI_MODEL\n3. Haz clic en Descargar en un tamaño que no esté " +
                "descargado.\n4. Mientras se descarga, apaga el Wi-Fi o desconecta el cable de " +
                "red y espera medio minuto.\n5. Vuelve a encender la conexión y haz clic en " +
                "Reintentar."
        )

        expected(
            "El paso 4 muestra que la descarga se detuvo y pide revisar la conexión, con " +
                "Reintentar. En el paso 5 la barra sigue desde donde se detuvo, no desde cero."
        )
    }
}
