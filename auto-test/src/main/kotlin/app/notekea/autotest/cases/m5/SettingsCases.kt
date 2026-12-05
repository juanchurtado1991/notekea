package app.notekea.autotest.cases.m5

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.WELCOME
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.clickLast
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.relaunch
import app.notekea.core.domain.time.CalendarDate
import app.notekea.settings.presentation.files.DateFormatChoice
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder
import java.time.LocalDate

private const val LANGUAGE = "Language"
private const val OPEN_LAST = "Open the last vault at startup"
private const val SAVED_MILLIS = 10_000L

/**
 * The cases of 5.2, Settings as macOS's System Settings (`MVP_SMOKE_TEST.md`, the developer's choice of 2026-11-11):
 * Mod+, opens it, General's last vault, Files written to the vault's `.obsidian`, and the look, by eye.
 */
fun SuiteBuilder.settingsCases() {
    lastVault()
    filesInObsidian()
    look()
    language()
    macLook()
    memorySettings()
    webUpdateSettingCases()
}

private fun SuiteBuilder.language() {
    automated(
        id = "5.2-04",
        title = "Choosing Español in Settings → General shows Notekea in Spanish at once, and English brings it back"
    ) {
        openPlayground()
        pressInWindow(shortcut = Mod + Key.Comma)
        expectText(text = LANGUAGE)
        click(text = "English")
        click(text = "Español")
        expectText(text = "Idioma")
        expectText(text = "Abrir la última bóveda al iniciar")
        click(text = "Español")
        click(text = "English")
        expectText(text = LANGUAGE)
    }
}

private fun SuiteBuilder.macLook() {
    manual(id = "5.2-05", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)
        title(text = "El rediseño al estilo macOS, en tu sistema")

        steps(
            text =
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba) y la nota Welcome.\n" +
                "2. Mira la barra lateral, una carpeta abierta y la nota elegida.\n3. Abre Ajustes " +
                "(Ctrl+, o ⌘, en macOS) y mira los botones, el interruptor y el menú de Idioma.\n4. " +
                "Abre el chat (Ctrl+L, ⌘L en macOS) y haz una pregunta si hay un modelo.\n5. Haz clic " +
                "derecho en una nota de la lista y elige Eliminar nota; luego Cancelar."
        )

        expected(
            text =
            "La barra lateral es de un gris propio, distinto de la nota, con encabezados pequeños en " +
                "negrita (Marcadores, Archivos), los números de cada carpeta en gris y la nota elegida " +
                "rellena del color del tema con letras blancas. El texto de la interfaz se ve " +
                "compacto, como en una app de Mac, y la nota se lee igual que antes. Los botones son " +
                "bajos, el secundario blanco con borde fino, y el menú de Idioma tiene la doble flecha. " +
                "En el chat la pregunta va en negrita, sin burbujas, y las fuentes como líneas. En " +
                "macOS el aviso de eliminar muestra el logo arriba y los botones uno debajo del otro; " +
                "en Windows y Linux, en fila. Todo se lee bien en modo claro y oscuro."
        )
    }
}

private fun SuiteBuilder.memorySettings() {
    manual(id = "5.2-08", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)
        title(text = "La memoria del chat en Ajustes")

        steps(
            text =
            "1. En Notekea, abre la Playground Vault y Ajustes → Memoria del chat.\n2. Escribe " +
                "Colombia en el país.\n3. Apaga y vuelve a encender recordar entre conversaciones.\n4. " +
                "Haz clic derecho en una línea de lo que el chat aprendió y elige Olvidar.\n5. Haz clic " +
                "en Olvidar todo… y confirma."
        )

        expected(
            text =
            "Una sección de la barra lateral como en los Ajustes del Sistema de macOS: el interruptor, " +
                "los campos de Sobre ti y lo aprendido con su fecha. El país pasa a ser \"I live in " +
                "Colombia\" en Notekea/Memory.md un momento después de escribirlo. Olvidar saca su " +
                "línea. Olvidar todo mueve la nota a .trash después de confirmar."
        )
    }
}

private fun SuiteBuilder.lastVault() {
    automated(
        id = "5.2-01",
        title = "Mod+, opens Settings on General, and turning off the last vault starts on the welcome screen"
    ) {
        openPlayground()
        pressInWindow(shortcut = Mod + Key.Comma)
        expectText(text = LANGUAGE)
        clickIcon(label = OPEN_LAST)
        // The switch turns off once the choice is saved: a relaunch before that read the old one (macOS, busy).
        expectSwitchOff(label = OPEN_LAST)
        relaunch()
        expectText(text = "Open folder…")
        expectNoText(text = WELCOME)
    }
}

private fun SuiteBuilder.filesInObsidian() {
    automated(
        id = "5.2-02",
        title = "Settings → Files writes the date format chosen to the vault's .obsidian, as Obsidian keeps it"
    ) {
        openPlayground()

        pressInWindow(shortcut = Mod + Key.Comma)
        // With bookmarks, the tree's section header says Files too: Settings' section is drawn over it, last.
        clickLast(text = "Files")
        // Each format shows as a day written in it (the developer's request of 2026-11-13), never as its letters:
        // today, or a day over 12 on the first twelve of the month, as the app picks it.
        val today = LocalDate.now()
        val date = CalendarDate(year = today.year, month = today.monthValue, day = today.dayOfMonth)
        val choices = DateFormatChoice.choicesOf(today = date, current = "")
        click(text = choices.first { it.format == "YYYY-MM-DD" }.example)
        click(text = choices.first { it.format == "DD-MM-YYYY" }.example)

        expectFile(
            path = "$PLAYGROUND/.obsidian/daily-notes.json",
            containing = "\"format\": \"DD-MM-YYYY\""
        )
    }
}

private fun SuiteBuilder.look() {
    manual(id = "5.2-03", reason = ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(
            text =
            "Ajustes se ve como los Ajustes del Sistema de macOS, y el editor sigue el " +
                "Tamaño del texto y el Ancho de línea"
        )

        steps(
            text =
            "1. Abre la Playground Vault y una nota larga; pulsa Ctrl+, (⌘, en macOS).\n2. " +
                "Mira cada sección de la barra lateral.\n3. En Editor elige Tamaño del texto 20 " +
                "pt y Ancho de línea Legible, luego Ancho completo; mira la nota detrás.\n4. " +
                "Vuelve a poner Tamaño del texto en 16 pt y Ancho de línea en Ancho."
        )

        expected(
            text =
            "Paso 2: una barra lateral con un icono cuadrado de color por sección; los " +
                "ajustes de cada sección en grupos redondeados, el nombre a la izquierda y el " +
                "control a la derecha, y una nota breve bajo algunos grupos. Paso 3: el texto de " +
                "la nota crece, con los encabezados y el código, y sus líneas pasan a una " +
                "columna estrecha y luego a todo el panel. El paso 4 la deja como estaba."
        )
    }
}

/** Waits until the switch [label] is off, which it shows once the choice is saved. */
private fun CaseScope.expectSwitchOff(label: String) {
    step(description = "Expect “$label” off")

    ui.waitUntilAtLeastOneExists(
        matcher = hasContentDescription(value = label) and isOff(),
        timeoutMillis = SAVED_MILLIS
    )
}
