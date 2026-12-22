package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import app.notekea.autotest.leaveVault
import app.notekea.autotest.notekea
import app.notekea.autotest.openVault
import app.notekea.autotest.relaunch
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val OPEN_FOLDER = "Open folder…"
private const val CREATE = "Create new vault"
private const val CREATE_CONFIRM = "Create vault"
private const val NO_NOTES = "This folder has no notes yet"
private const val NOT_FOUND = "Folder not found"

/** The cases of 1.3, opening a vault (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.vaultCases() {
    firstLaunch()
    vaultOpens()
    lastVaultReopens()
    recentVaults()
    openFolderShortcut()
    movedVault()
    createVault()
    badVaultName()
    lockedVault()
    createVaultByKeyboard()
}

private fun SuiteBuilder.firstLaunch() {
    automated("1.3-01", "The first launch shows the welcome screen") {
        expectText(OPEN_FOLDER)

        listOf(CREATE, "Plain Markdown", "Works with Obsidian", "Local AI", "Private").forEach {
            expectText(it)
        }

        expectNoText("Recent")
    }
}

private fun SuiteBuilder.vaultOpens() {
    automated("1.3-02", "A vault opens with its notes, without hidden folders") {
        openPersonalNotes()

        listOf("Ideas", "Journal", "Projects", "Recipes", "Travel", "attachments").forEach {
            expectText(it)
        }

        expectNoText(".obsidian")
        expectNoText(".trash")
        click("attachments")
        expectText("shopping.txt")
    }
}

private fun SuiteBuilder.lastVaultReopens() {
    automated("1.3-03", "The last vault reopens at launch") {
        openPersonalNotes()
        relaunch()
        expectText(WELCOME)
        expectNoText(OPEN_FOLDER)
    }
}

private fun SuiteBuilder.recentVaults() {
    automated("1.3-04", "Recent vaults, the most recent first") {
        openPersonalNotes()

        openAnother("Work Obsidian", "Projects")

        openAnother("Empty Vault", NO_NOTES)

        leaveVault()
        expectText("Just now")

        val order = listOf("Empty Vault", "Work Obsidian", PERSONAL_NOTES).map { top(it) }

        if (order != order.sorted()) {
            throw CaseFailure(
                "expected Empty Vault, Work Obsidian, Personal Notes in that order"
            )
        }
    }
}

private fun SuiteBuilder.openFolderShortcut() {
    manual("1.3-05", ManualReason.SYSTEM) {
        prepare(PERSONAL_NOTES)
        title("Ctrl+O (Cmd+O) abre el selector de carpetas")

        steps(
            "1. En Notekea, si hay una bóveda abierta, haz clic en Abrir otra bóveda abajo a " +
                "la izquierda.\n2. Pulsa Ctrl+O (Cmd+O en macOS) y luego Cancelar en la ventana " +
                "que se abre.\n3. Abre cualquier bóveda de la carpeta Test data, haz clic dentro " +
                "de una nota y pulsa de nuevo Ctrl+O (Cmd+O)."
        )

        expected(
            "La ventana del sistema para elegir una carpeta se abre las dos veces. " +
                "Cancelarla no cambia nada."
        )
    }
}

private fun SuiteBuilder.movedVault() {
    automated("1.3-06", "A moved vault can be located or removed") {
        openPersonalNotes()

        openAnother("Movable Vault", WELCOME)

        relaunch {
            Files.move(folders.data.resolve("Movable Vault"), folders.data.resolve("Moved Vault"))

            Files.move(
                folders.data.resolve(PERSONAL_NOTES),
                folders.data.resolve("Personal Notes moved")
            )
        }

        expectText(NOT_FOUND)

        ui.onAllNodes(hasText("Remove")).onFirst().clickWhenStill()

        expectNoText("Movable Vault")

        notekea().folderPicker.nextPick = folders.data.resolve("Personal Notes moved").toString()

        click("Locate…")
        expectText(WELCOME)
    }
}

private fun SuiteBuilder.createVault() {
    automated("1.3-07", "Create new vault makes an empty vault in Documents") {
        click(CREATE)
        expectText("My Notes")
        click(CREATE_CONFIRM)
        expectText(NO_NOTES)
        val created = notekea().home.resolve("Documents/My Notes")

        val contents = Files.list(created).use { files ->
            files.map { it.fileName.toString() }.toList()
        }

        if (contents.any {
                it != ".obsidian"
            }
        ) {
            throw CaseFailure("expected My Notes to be empty, it holds $contents")
        }
    }
}

private fun SuiteBuilder.badVaultName() {
    automated("1.3-08", "A vault name that cannot be used is explained") {
        click(CREATE)

        notekea().folderPicker.nextPick = folders.data.resolve("New Vault Location").toString()

        click("Change…")
        click(CREATE_CONFIRM)

        expectText("already has files in it", true)

        click("My Notes")
        clearText()
        type("a/b")
        click(CREATE_CONFIRM)

        expectText(
            "Enter a name that is not too long and has no characters like / : * ? or quotes."
        )

        click("a/b")
        type("c")

        expectNoText(
            "Enter a name that is not too long and has no characters like / : * ? or quotes."
        )
    }
}

private fun SuiteBuilder.lockedVault() {
    manual("1.3-09", ManualReason.COSTLY) {
        prepare("Locked Vault")
        title("Una bóveda cuya carpeta no se puede leer")

        steps(
            "1. En Notekea, abre la Locked Vault (mira DATOS DE PRUEBA arriba) y luego haz " +
                "clic en Abrir otra bóveda.\n2. Quítate el permiso de lectura de la carpeta " +
                "Locked Vault: en Windows, clic derecho › Propiedades › Seguridad › Editar, " +
                "selecciona tu usuario y marca Denegar en Lectura; en macOS, Obtener información " +
                "› Compartir y permisos, tu usuario en Sin acceso; en Linux, ejecuta chmod 000 " +
                "sobre ella.\n3. Haz clic en Locked Vault en Recientes.\n4. Haz clic en otra " +
                "bóveda de Recientes, pulsa Ctrl+O (Cmd+O en macOS) y elige la carpeta Locked " +
                "Vault.\n5. Devuelve el permiso de la misma forma."
        )

        expected(
            "Las dos veces un aviso nombra la carpeta y dice que revises sus permisos (en el " +
                "paso 4, sobre la bóveda abierta); Descartar lo oculta. Nada se cierra de golpe."
        )
    }
}

private fun SuiteBuilder.createVaultByKeyboard() {
    automated("1.3-10", "Create new vault with the keyboard only") {
        click(CREATE)
        clearText()
        type("Keyboard vault")
        press(Key.Escape)
        expectNoText(CREATE_CONFIRM)
        click(CREATE)
        press(Key.Enter)
        expectText(NO_NOTES)
    }
}

private fun CaseScope.openAnother(name: String, shownText: String) {
    leaveVault()
    openVault(name, shownText)
}

private fun CaseScope.top(text: String): Float = ui
    .onAllNodes(hasText(text))
    .onFirst()
    .fetchSemanticsNode()
    .boundsInRoot
    .top
