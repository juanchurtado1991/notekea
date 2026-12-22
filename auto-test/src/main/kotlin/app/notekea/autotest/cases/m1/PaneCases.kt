package app.notekea.autotest.cases.m1

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasText
import app.notekea.autotest.SmokeScenarios
import app.notekea.autotest.clickInOutline
import app.notekea.autotest.clickInTree
import app.notekea.autotest.noteText
import app.notekea.autotest.openNote
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.relaunch
import app.notekea.autotest.typeAtEnd
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder
import com.testbuddy.isShown

private const val WELCOME_TEXT = "This is a sample vault"
private const val SHARED_NOTE = "Shared note"
private const val SHARED_NOTE_TEXT = "Another app changes or deletes this note"

// A heading in the middle of the note, as the case says: the end of a note is where the scroll stops short.
private const val OUTLINE_MIDDLE = "Serving note 1:"
private const val TYPED_BEFORE_MOVE = "Typed just before the move"
private const val OPEN_PLAYGROUND = "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba)."

/** The cases of 1.11 about two panes, the tabs' memory and the folders' cards (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.paneCases() {
    splitRight()
    tabBetweenPanes()
    placeKept()
    sessionKept()
    folderCards()
    nativeTitleBar()
    windowSize()
    quickFolderClicks()
    reorderTabs()
    tabSlides()
    tabMovedWhileTyping()
}

private fun SuiteBuilder.splitRight() {
    automated("1.11-07", "Mod+Shift+D moves the tab to a pane on the right") {
        openTwoNotes()
        pressInWindow(Mod + Shift + Key.D)
        expectShown(WELCOME_TEXT)
        expectShown(AREPAS_FLOUR)

        if (tabLeft(name = "Arepas") < tabLeft(WELCOME)) {
            throw CaseFailure("expected Arepas in the right pane")
        }

        pressInWindow(Mod + Shift + Key.D)
        expectShown(WELCOME_TEXT)
        rightClickTab(WELCOME)
        expectText("Move to the other pane")
        expectNoText("Split right")
        press(Key.Escape)
    }
}

private fun SuiteBuilder.tabBetweenPanes() {
    automated(
        "1.11-08",
        "A tab dragged to the other pane moves there, and an empty pane closes"
    ) {
        openTwoNotes()
        pressInWindow(Mod + Shift + Key.D)
        expectShown(AREPAS_FLOUR)
        val target = tab("Arepas").fetchSemanticsNode().boundsInRoot

        dragTab(
            WELCOME,
            Offset(
                target.right + DROP_MARGIN - tabCenterX(WELCOME),
                0f
            )
        )

        expectTabOrder(listOf("Arepas", WELCOME))
        expectShown(WELCOME_TEXT)

        expectNoText(AREPAS_FLOUR, true)
    }
}

private fun SuiteBuilder.placeKept() {
    automated("1.11-09", "A tab shows the same part of its note when it comes back") {
        openPlaygroundNote("Outline practice", "Arepas guide")
        clickInOutline("Serving")
        expectOnScreen(OUTLINE_MIDDLE)
        clickInTree(WELCOME)
        tab("Outline practice").clickWhenStill()
        expectOnScreen(OUTLINE_MIDDLE)
    }
}

private fun SuiteBuilder.sessionKept() {
    automated(
        "1.11-10",
        "The tabs and the split come back, without a note deleted while closed"
    ) {
        openTwoNotes()
        pressInWindow(Mod + Shift + Key.D)
        expectShown(AREPAS_FLOUR)
        relaunch()
        expectShown(WELCOME_TEXT)
        expectShown(AREPAS_FLOUR)
        openNote(SHARED_NOTE, SHARED_NOTE_TEXT)
        relaunch { SmokeScenarios(folders.data, folders.data).deleteNote() }
        expectShown(AREPAS_FLOUR)
        expectNoTab(SHARED_NOTE)
        expectNoText("couldn't be opened", true)
    }
}

private fun SuiteBuilder.folderCards() {
    automated(
        "1.11-11",
        "A folder opens as a grid of cards that open what they show"
    ) {
        openPlayground()

        clickInTree("Editor")

        listOf("Embeds", "Images and files", "Read mode").forEach { card(it) }

        if (card(name = "Embeds").top() > card("Read mode").top()) {
            throw CaseFailure("expected the subfolder Embeds before the notes")
        }

        card("Read mode").clickWhenStill()
        expectShown("Some **bold**")
        clickInTree("attachments")

        listOf("Arepas plate.png", "Market photo.jpg", "broken.png").forEach { card(it) }
    }
}

private fun SuiteBuilder.nativeTitleBar() {
    manual("1.11-12", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)
        title("La parte de arriba de la ventana, con los botones del sistema")

        steps(
            "$OPEN_PLAYGROUND\n2. Abre algunas notas y mira la parte de arriba de la ventana.\n3. " +
                "Oculta la barra lateral (Ctrl+\\, Cmd+\\ en macOS) y vuelve a mirar.\n4. En macOS, " +
                "arrastra la ventana desde la fila de las pestañas y haz doble clic en un espacio vacío " +
                "de esa fila."
        )

        expected(
            "Los botones de cerrar, minimizar y maximizar son los de tu sistema. En Windows y Linux " +
                "las pestañas están debajo de la barra de título del sistema. En macOS la barra " +
                "lateral sube hasta arriba con los botones sobre su color y las pestañas ocupan la " +
                "fila del título; con la barra lateral oculta, las pestañas empiezan después de los " +
                "botones. Arrastrar la fila mueve la ventana y el doble clic la maximiza."
        )
    }
}

private fun SuiteBuilder.windowSize() {
    manual("1.11-13", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)
        title("La ventana mantiene un tamaño razonable")

        steps(
            "$OPEN_PLAYGROUND\n2. Sal de Notekea y ábrelo de nuevo.\n3. Haz clic en Abrir " +
                "otra bóveda abajo a la izquierda y mira la ventana; luego abre la Playground " +
                "Vault desde Recientes. Hazlo dos veces más.\n4. Cambia el tamaño de la ventana, " +
                "sal y abre Notekea una vez más."
        )

        expected(
            "La ventana se abre centrada, nunca más grande que la pantalla, mostrando las " +
                "herramientas, la lista de notas, una nota y el índice. Mantiene su tamaño " +
                "cuando una bóveda se abre o se cierra, y el tamaño que le diste se queda."
        )
    }
}

private fun SuiteBuilder.quickFolderClicks() {
    automated("1.11-14", "Opening and closing folders quickly never shows an error") {
        openPlayground()

        clickIcon("Collapse all folders")

        repeat(QUICK_CLICKS) {
            val isEven = it % 2 == 0
            clickInTree(if (isEven) "Recipes" else "Travel")
        }

        expectTextStaysAway("Something went wrong", true)
    }
}

private fun SuiteBuilder.reorderTabs() {
    automated("1.11-15", "Tabs are reordered by dragging them along the row") {
        openPlayground()

        expandInTree("Recipes")
        clickInTree(WELCOME)
        clickInTree("Arepas")
        clickInTree("Ideas")
        expectTabOrder(listOf(WELCOME, "Arepas", "Ideas"))

        dragTab(
            WELCOME,
            Offset(
                tabLeft(name = "Ideas") - DROP_MARGIN - tabCenterX(WELCOME),
                0f
            )
        )

        expectTabOrder(listOf("Arepas", WELCOME, "Ideas"))

        dragTab(
            "Ideas",
            Offset(
                tabLeft(name = WELCOME) - DROP_MARGIN - tabCenterX("Ideas"),
                0f
            )
        )

        expectTabOrder(listOf("Arepas", "Ideas", WELCOME))
        // Dropping a tab in the first place does not register with synthetic mouse input, though it does with a
        // person's mouse: 1.11-16 walks the tester through it.
    }
}

private fun SuiteBuilder.tabMovedWhileTyping() {
    automated("1.11-17", "A tab moved right after typing keeps the last keystrokes") {
        openTwoNotes()
        typeAtEnd(AREPAS_FLOUR, TYPED_BEFORE_MOVE)
        pressInWindow(Mod + Shift + Key.D)
        expectText(TYPED_BEFORE_MOVE, true)
        expectShown(WELCOME_TEXT)
        expectNoText("This note changed outside Notekea", true)
    }
}

private fun SuiteBuilder.tabSlides() {
    manual("1.11-16", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("Una pestaña arrastrada se desliza por la fila")

        steps(
            "$OPEN_PLAYGROUND\n2. Abre tres notas y arrastra despacio la última pestaña por " +
                "la fila hasta soltarla en el primer lugar."
        )

        expected(
            "Mientras la arrastras, la pestaña se queda en la línea de la fila y las demás " +
                "se apartan para abrirle lugar; al soltarla, se desliza al primer lugar y se " +
                "queda ahí."
        )
    }
}

private fun CaseScope.openTwoNotes() {
    openPlayground()
    expandInTree("Recipes")
    clickInTree(WELCOME)
    clickInTree("Arepas")
}

/** The card of a folder's grid showing [name]: of the elements showing it, the one furthest right. */
private fun CaseScope.card(name: String): SemanticsNodeInteraction {
    expectText(name)
    val nodes = ui.onAllNodes(hasText(name))
    val count = nodes.fetchSemanticsNodes().size

    return (0 until count)
        .map {
            nodes[it]
        }.filter { it.isShown() }
        .maxBy { it.fetchSemanticsNode().boundsInRoot.left }
}

private fun SemanticsNodeInteraction.top(): Float = fetchSemanticsNode().boundsInRoot.top

private fun CaseScope.expectOnScreen(text: String) {
    ui.waitUntil(timeoutMillis = 10_000) {
        val nodes = ui.onAllNodes(
            hasText(text, true)
        )

        val count = nodes.fetchSemanticsNodes().size

        (0 until count).any { nodes[it].isShown() }
    }
}

private const val DROP_MARGIN = 8f
private const val QUICK_CLICKS = 20
