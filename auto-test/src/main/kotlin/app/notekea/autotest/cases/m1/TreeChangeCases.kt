package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeTimeoutException
import app.notekea.autotest.SmokeScenarios
import app.notekea.autotest.clickInTree
import app.notekea.autotest.notekea
import app.notekea.autotest.openVault
import app.notekea.autotest.relaunch
import app.notekea.autotest.rightClickInTree
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.HostSystem
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val DELETE_NOTE = "Delete note"
private const val REVEAL_WAIT_MILLIS = 10_000L

/** The cases of 1.4 that change the tree: deleting, other apps, a large vault, the sidebar (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.treeChangeCases() {
    deleteNoteAndFolder()
    showInFiles()
    outsideChanges()
    largeVault()
    sidebarHides()
    vaultMovedWhileOpen()
    restoreFromTrash()
    noteIcons()
}

private fun SuiteBuilder.deleteNoteAndFolder() {
    automated("1.4-07", "Deleting a note and a folder, after a question") {
        openPlayground()
        clickInTree("Travel")
        clickInTree("Packing checklist")
        clickInTree("Packing checklist")
        pressDelete()
        expectText("Delete this note?")
        click("Cancel")
        expectFile("$PLAYGROUND/Travel/Packing checklist.md")
        clickInTree("Packing checklist")
        pressDelete()
        click(DELETE_NOTE)
        expectNoFile("$PLAYGROUND/Travel/Packing checklist.md")
        clickInTree("Travel")
        pressDelete()
        expectText("Delete this folder?")
        click("Delete folder")
        expectNoFile("$PLAYGROUND/Travel/Lisbon trip.md")
    }
}

private fun SuiteBuilder.showInFiles() {
    automated(
        "1.4-08",
        "Show in Files asks the file manager for the note, from the right click and from Shift+F10"
    ) {
        openPlayground()

        // Each system names its file manager (Show in Finder, Show in File Explorer).
        val reveal = when (system) {
            HostSystem.MACOS -> "Show in Finder"
            HostSystem.WINDOWS -> "Show in File Explorer"
            HostSystem.LINUX -> "Show in Files"
        }

        rightClickInTree(WELCOME)
        click(reveal)
        awaitRevealed(1)

        clickInTree(WELCOME)
        press(Shift + Key.F10)
        click(reveal)
        awaitRevealed(2)
    }
}

/** Waits until the case's file manager was asked [times] times for the Welcome note. */
private fun CaseScope.awaitRevealed(times: Int) {
    step("Expect Welcome shown in the file manager $times time(s)")

    try {
        ui.waitUntil(timeoutMillis = REVEAL_WAIT_MILLIS) {
            notekea().fileRevealer.revealed.count { it.name == "$WELCOME.md" } >= times
        }
    } catch (exception: ComposeTimeoutException) {
        throw CaseFailure(message = "expected Welcome shown $times time(s)").apply {
            initCause(exception)
        }
    }
}

private fun SuiteBuilder.outsideChanges() {
    automated("1.4-09", "Changes by other apps show without a click") {
        openPlayground()
        clickInTree("Ideas")
        expectText("Reading list")
        SmokeScenarios(folders.data, folders.data).outside()
        expectText("Inbox")
        expectNoText("Reading list")
    }
}

private fun SuiteBuilder.largeVault() {
    automated("1.4-10", "A large vault opens quickly, and at once the second time") {
        openVault("Ghost Serializer", "ghost-compiler", false)
        listOf("ghost-api", "ghost-ktor").forEach { expectText(it) }
        relaunch()
        expectText("ghost-compiler")
    }
}

private fun SuiteBuilder.sidebarHides() {
    automated("1.4-11", "The sidebar hides and shows, and stays as it was left") {
        openPlayground()
        press(Mod + Key.Backslash)
        expectNoText("Recipes")
        press(Mod + Key.Backslash)
        expectText("Recipes")
        clickIcon("Minimize sidebar")
        expectNoText("Recipes")
        relaunch()
        expectNoText("Recipes")
        clickIcon("Files")
        expectText("Recipes")
    }
}

private fun SuiteBuilder.vaultMovedWhileOpen() {
    automated("1.4-12", "A vault moved while it is open is explained") {
        openVault("Movable Vault", WELCOME)
        Files.move(folders.data.resolve("Movable Vault"), folders.data.resolve("Moved Vault"))
        expectText("Notekea can’t find", true)
        click("Try again")
        expectText("Notekea can’t find", true)
    }
}

private fun SuiteBuilder.restoreFromTrash() {
    manual("1.4-13", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)
        title("Una nota eliminada vuelve desde la papelera del sistema")

        steps(
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. " +
                "Elimina la nota Travel › Packing checklist (selecciónala y pulsa Suprimir, en " +
                "macOS Delete o Cmd+Delete, y luego Eliminar nota).\n3. Abre la papelera del " +
                "sistema (Papelera de reciclaje en Windows, Papelera en macOS y Linux) y " +
                "restáurala."
        )

        expected(
            "Packing checklist vuelve a estar bajo Travel en Notekea en menos de un segundo, " +
                "sin hacer clic en nada."
        )
    }
}

private fun SuiteBuilder.noteIcons() {
    manual("1.4-14", ManualReason.EYES) {
        prepare(SAMPLE)
        title("Home, las plantillas y las notas diarias tienen sus propios iconos")

        steps(
            "1. En Notekea, abre la Sample Vault (mira DATOS DE PRUEBA arriba).\n2. En la " +
                "lista de la izquierda, mira el icono de Home, abre la carpeta Templates y luego " +
                "Journal › Daily, y mira sus notas."
        )

        expected(
            "Home tiene una casa. Daily y Meeting, en Templates, tienen el icono de " +
                "plantilla en el color de su carpeta. Las notas de Journal › Daily tienen un " +
                "calendario en el color de Journal. Todas las demás notas tienen una página."
        )
    }
}

private fun CaseScope.pressDelete() {
    if (system == HostSystem.MACOS) {
        press(Mod + Key.Backspace)
    } else {
        press(Key.Delete)
    }
}
