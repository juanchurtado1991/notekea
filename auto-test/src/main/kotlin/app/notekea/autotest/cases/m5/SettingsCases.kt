package app.notekea.autotest.cases.m5

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.CaseApp
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.WELCOME
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.clickLast
import app.notekea.autotest.notekea
import app.notekea.autotest.relaunch
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.platform.domain.ProjectPages
import app.notekea.feature.settings.presentation.files.DateFormatChoice
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder
import java.time.LocalDate

private const val LANGUAGE = "Language"
private const val LICENSES = "licenses/LICENSES.txt"
private const val PRIVACY_PAGE = "/PRIVACY.md"
private const val REPORT_FORM = "/issues/new?template=bug_report.yml"
private const val OPEN_LAST = "Open the last vault at startup"

fun SuiteBuilder.settingsCases() {
    lastVault()
    filesInObsidian()
    look()
    language()
    macLook()
    memorySettings()
    webUpdateSettingCases()
    licensesAndPrivacy()
    reportProblem()
    checkForUpdates()
}

private fun SuiteBuilder.licensesAndPrivacy() {
    automated(
        "5.3-01",
        "Settings → About opens the licenses that come with the app, and the privacy page"
    ) {
        openPlayground()
        press(Mod + Key.Comma)
        expectText(LANGUAGE)
        clickLast("About")
        click("Open licenses")
        ui.waitUntil(timeoutMillis = waitMillis) { RelativePath(LICENSES) in notekea().fileOpener.opened }
        click("Read the privacy page")
        ui.waitUntil(timeoutMillis = waitMillis) { notekea().linkOpener.opened.any { it.endsWith(PRIVACY_PAGE) } }
    }
}

private fun SuiteBuilder.reportProblem() {
    automated("5.2-11", "Report a problem copies the version and the system, and opens the form on GitHub") {
        openPlayground()
        press(Mod + Key.Comma)
        clickLast("About")
        expectText("You need a free GitHub account", true)
        click("Open the form")
        expectText("Copied: paste it in the form.")

        ui.waitUntil(timeoutMillis = waitMillis) {
            notekea().linkOpener.opened.any { it.endsWith(REPORT_FORM) } &&
                notekea()
                    .clipboard.copied
                    .orEmpty()
                    .startsWith("Version: ")
        }
    }
}

private fun SuiteBuilder.checkForUpdates() {
    automated(
        "5.2-12",
        "Check for updates, in Settings → About, says there is a new version and opens its page"
    ) {
        openPlayground()
        press(Mod + Key.Comma)
        clickLast("About")
        expectText("Updates")
        expectNoText("is out", true)
        click("Check for updates")
        expectText("Version ${CaseApp.NEWEST_VERSION} is out")
        click("Open the download page")

        ui.waitUntil(timeoutMillis = waitMillis) {
            notekea().linkOpener.opened == listOf(ProjectPages.NEWEST_RELEASE)
        }
    }
}

private fun SuiteBuilder.language() {
    automated(
        "5.2-04",
        "Choosing Español in Settings → General shows Notekea in Spanish at once, and English brings it back"
    ) {
        openPlayground()
        press(Mod + Key.Comma)
        expectText(LANGUAGE)
        click("English")
        click("Español")
        expectText("Idioma")
        expectText("Abrir la última bóveda al iniciar")
        click("Español")
        click("English")
        expectText(LANGUAGE)
    }
}

private fun SuiteBuilder.macLook() {
    manual("5.2-05", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("El rediseño al estilo macOS, en tu sistema")

        steps(
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba) y la nota Welcome.\n" +
                "2. Mira la barra lateral, una carpeta abierta y la nota elegida.\n3. Abre Ajustes " +
                "(Ctrl+, o ⌘, en macOS) y mira los botones, el interruptor y el menú de Idioma.\n4. " +
                "Abre el chat (Ctrl+L, ⌘L en macOS) y haz una pregunta si hay un modelo.\n5. Haz clic " +
                "derecho en una nota de la lista y elige Eliminar nota; luego Cancelar."
        )

        expected(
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
    manual("5.2-08", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("La memoria del chat en Ajustes")

        steps(
            "1. En Notekea, abre la Playground Vault y Ajustes → Memoria del chat.\n2. Escribe " +
                "Colombia en el país y pulsa Intro.\n3. Apaga y vuelve a encender recordar entre conversaciones.\n4. " +
                "Haz clic derecho en una línea de lo que el chat aprendió y elige Olvidar.\n5. Haz clic " +
                "en Olvidar todo… y confirma."
        )

        expected(
            "Una sección de la barra lateral como en los Ajustes del Sistema de macOS: el interruptor, " +
                "los campos de Sobre ti y lo aprendido con su fecha. El país pasa a ser \"I live in " +
                "Colombia\" en notekea/Memory.md al pulsar Intro o salir del campo. Olvidar saca su " +
                "línea. Olvidar todo mueve la nota a la papelera (la del sistema, o .trash de la " +
                "bóveda) después de confirmar."
        )
    }
}

private fun SuiteBuilder.lastVault() {
    automated(
        "5.2-01",
        "Mod+, opens Settings on General, and turning off the last vault starts on the welcome screen"
    ) {
        openPlayground()
        press(Mod + Key.Comma)
        expectText(LANGUAGE)
        clickIcon(OPEN_LAST)
        // The switch turns off once the choice is saved; a relaunch before that reads the old one.
        expectSwitchOff(OPEN_LAST)
        relaunch()
        expectText("Open folder…")
        expectNoText(WELCOME)
    }
}

private fun SuiteBuilder.filesInObsidian() {
    automated(
        "5.2-02",
        "Settings → Files writes the date format chosen to the vault's .obsidian, as Obsidian keeps it"
    ) {
        openPlayground()

        press(Mod + Key.Comma)
        clickLast("Files")
        val today = LocalDate.now()
        val date = CalendarDate(today.year, today.monthValue, today.dayOfMonth)
        val choices = DateFormatChoice.choicesOf(date, "")
        click(choices.first { it.format == "YYYY-MM-DD" }.example)
        click(choices.first { it.format == "DD-MM-YYYY" }.example)

        expectFile("$PLAYGROUND/.obsidian/daily-notes.json", containing = "\"format\": \"DD-MM-YYYY\"")
    }
}

private fun SuiteBuilder.look() {
    manual("5.2-03", ManualReason.EYES) {
        prepare(PLAYGROUND)

        title(
            "Ajustes se ve como los Ajustes del Sistema de macOS, y el editor sigue el " +
                "Tamaño del texto y el Ancho de línea"
        )

        steps(
            "1. Abre la Playground Vault y una nota larga; pulsa Ctrl+, (⌘, en macOS).\n2. " +
                "Mira cada sección de la barra lateral.\n3. En Editor elige Tamaño del texto 20 " +
                "pt y Ancho de línea Legible, luego Ancho completo; mira la nota detrás.\n4. " +
                "Vuelve a poner Tamaño del texto en 16 pt y Ancho de línea en Ancho."
        )

        expected(
            "Paso 2: una barra lateral con un icono cuadrado de color por sección; los " +
                "ajustes de cada sección en grupos redondeados, el nombre a la izquierda y el " +
                "control a la derecha, y una nota breve bajo algunos grupos. Paso 3: el texto de " +
                "la nota crece, con los encabezados y el código, y sus líneas pasan a una " +
                "columna estrecha y luego a todo el panel. El paso 4 la deja como estaba."
        )
    }
}
