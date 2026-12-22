package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasContentDescription
import app.notekea.autotest.clickInTree
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.expectOrderOnScreen
import app.notekea.autotest.leaveVault
import app.notekea.autotest.openNote
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.typeAtEnd
import app.notekea.autotest.waitForResult
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder

private const val PLATE = "Arepas plate.png"
private const val IMAGES = "Images and files"
private val JOURNAL_DAYS = listOf("2026-10-20", "2026-10-21", "2026-10-22")

/** The cases of 1.18, what the editor lets go of and reads again (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.memoryCases() {
    savedOnSwitchingVault()
    sharpPictures()
    picturesComeBack()
    namesInOrder()
}

private fun SuiteBuilder.savedOnSwitchingVault() {
    automated("1.18-01", "A word typed just before switching vaults is saved") {
        openPlaygroundNote("Arepas", AREPAS_FLOUR)
        typeAtEnd(AREPAS_FLOUR, "\nLast word.")
        leaveVault()
        expectText("Open folder…")
        click(PLAYGROUND)
        expectText(WELCOME)
        openNote("Arepas", "Last word.")
        expectFile("$PLAYGROUND/Recipes/Arepas.md", containing = "Last word.")
    }
}

private fun SuiteBuilder.sharpPictures() {
    manual("1.18-02", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("Las tarjetas de una carpeta y una imagen abierta se ven nítidas")

        steps(
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Haz " +
                "clic en la carpeta de adjuntos en la lista de la izquierda y mira la tarjeta de " +
                "Market photo.jpg.\n3. Haz clic en esa tarjeta."
        )

        expected(
            "La tarjeta muestra la foto recortada a la tarjeta y nítida: arriba se lee " +
                "\"Market photo 4000 x 3000\". La foto se abre en una pestaña y se ve entera y " +
                "nítida."
        )
    }
}

private fun SuiteBuilder.picturesComeBack() {
    automated("1.18-03", "A note's pictures show again when its tab comes back") {
        openPlaygroundNote(IMAGES, "A picture at its own size")
        cursorToNoteStart()
        expectPictures(2)
        openNote("Arepas", AREPAS_FLOUR)
        tab(IMAGES).clickWhenStill()
        expectPictures(2)
    }
}

private fun SuiteBuilder.namesInOrder() {
    automated(
        "1.18-04",
        "Names with numbers are listed in order, in the quick switcher and the tree"
    ) {
        openPlaygroundNote(WELCOME, "This is a sample vault")
        pressInWindow(Mod + Key.P)
        type("2026-10")
        JOURNAL_DAYS.forEach { waitForResult(it) }
        expectOrderOnScreen(JOURNAL_DAYS)
        press(Key.Escape)
        clickInTree("Journal")
        expectOrderOnScreen(JOURNAL_DAYS)
    }
}

private fun CaseScope.expectPictures(atLeast: Int) {
    val holds = runCatching {
        ui.waitUntil(timeoutMillis = 10_000) {
            ui
                .onAllNodes(matcher = hasContentDescription(PLATE))
                .fetchSemanticsNodes()
                .size >= atLeast
        }
    }.isSuccess

    if (!holds) throw CaseFailure("expected the pictures of $IMAGES to show")
}
