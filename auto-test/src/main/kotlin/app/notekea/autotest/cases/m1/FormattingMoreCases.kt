package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.performTextReplacement
import app.notekea.autotest.cursorToNoteStart
import app.notekea.autotest.hasLabel
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder
import com.testbuddy.WindowSize

private const val PAN_LINE = "Remember that the pan stays hot for a long time."
private const val PLAIN_LINES = "Buy corn flour\nBuy fresh cheese\nSoak the beans"
private const val CHECKLIST = "- [ ] Buy corn flour\n- [ ] Buy fresh cheese\n- [x] Soak the beans"
private const val TIP = "> [!tip] Tip\n> Use a pan"
private const val TYPED_CODE = "val hello = \"World\" -> x // != y"

/** The formatting cases about More's formats, lists and code. */
internal fun SuiteBuilder.formattingMoreCases() {
    callouts()
    tableCodeDividerQuote()
    narrowToolbar()
    undoAndObsidian()
    listEditing()
    codeTyping()
    hiddenMarkdownCases()
}

private fun SuiteBuilder.callouts() {
    automated("1.17-06", "Callout wraps the line or inserts one, folded when asked") {
        openFormatting()
        select(PAN_LINE)
        openFromMore("Callout")
        expectText("A colored box for a tip, a warning", true)
        click("Start folded")
        click("Warning")
        expectInNote("> [!warning]- Warning\n> $PAN_LINE")
        cursorAtEnd()
        openFromMore("Callout")
        click("Start folded")
        click("Tip")
        expectInNote("> [!tip] Tip\n> Write here")
        expectSelected("Write here")
        type("Use a cast-iron pan")
        expectInNote("> [!tip] Tip\n> Use a cast-iron pan")
        cursorToNoteStart()
        expectNoText(PAN_LINE)
        click("Warning")
        expectText(PAN_LINE)
    }
}

private fun SuiteBuilder.tableCodeDividerQuote() {
    automated("1.17-07", "More inserts a table, a code block, a divider and a quote") {
        openFormatting()
        cursorAtEnd()
        openFromMore("Code block")

        listOf("Plain text", "Python", "JavaScript", "TypeScript", "Java", "C#", "C++", "Go", "Rust", "Shell")
            .forEach { expectText(it) }

        click("Kotlin")
        type("code")
        click("Save")
        expectInNote("```kotlin\ncode\n```")
        cursorAtEnd()
        openFromMore("Divider")
        expectInNote("\n---")
        cursorAtEnd()
        openFromMore("Quote")
        expectInNote("\n> Quote")
        cursorToNoteStart()
        expectText("Quote")
    }
}

private fun SuiteBuilder.narrowToolbar() {
    automated(
        "1.17-08",
        "In a narrow window the buttons that do not fit move to the top of More",
        window = WindowSize(800, 800)
    ) {
        openFormatting()

        if (hasLabel("Checklist")) {
            throw CaseFailure("expected Checklist inside More")
        }

        select(PLAIN_LINES)
        clickIcon("More")

        listOf("Checklist", "Bulleted list", "Insert template", "Web link").forEach {
            expectText(it)
        }

        click("Checklist")
        expectInNote("- [ ] Buy corn flour")
    }
}

private fun SuiteBuilder.undoAndObsidian() {
    manual("1.17-09", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)

        title(
            "Deshacer revierte un cambio de la barra, y Obsidian muestra los mismos formatos"
        )

        steps(
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba).\n2. Abre " +
                "Editor/Formatting practice, selecciona \"corn flour\" y haz clic en Negrita (B) " +
                "en la barra bajo el título.\n3. Pulsa Ctrl+Z (Cmd+Z en una Mac) y luego " +
                "Ctrl+Shift+Z (Cmd+Shift+Z).\n4. Da formato a la nota con la barra: un " +
                "encabezado, una lista de tareas, un enlace, una etiqueta, un destacado, una " +
                "tabla, un bloque de código y una cita. Espera a que diga \"Guardado\" abajo a " +
                "la derecha.\n5. Si Obsidian está instalado, abre ahí la Playground Vault y la " +
                "misma nota."
        )

        expected(
            "Ctrl+Z quita la negrita en un paso y Ctrl+Shift+Z la vuelve a poner. Obsidian " +
                "muestra el mismo encabezado, negrita, lista de tareas, enlace, etiqueta, " +
                "destacado, tabla, bloque de código y cita que dibuja Notekea."
        )
    }
}

private fun SuiteBuilder.listEditing() {
    automated(
        "1.17-10",
        "Enter, Tab and Backspace continue, nest and end lists and callouts"
    ) {
        openFormatting()

        editor().performTextReplacement(
            editorText().replace(PLAIN_LINES, CHECKLIST) + "\n$TIP"
        )

        cursorAt("- [x] Soak the beans")
        press(Key.Enter)
        type("Buy salt")
        expectInNote("- [x] Soak the beans\n- [ ] Buy salt")
        press(Key.Enter)
        press(Key.Enter)
        expectInNote("- [ ] Buy salt\n\n")
        cursorAt("Buy fresh cheese")
        press(Key.Tab)
        expectInNote("- [ ] Buy corn flour\n  - [ ] Buy fresh cheese")
        press(Shift + Key.Tab)
        expectInNote("- [ ] Buy corn flour\n- [ ] Buy fresh cheese")

        cursorAt("Buy salt", true)

        press(Key.Backspace)
        expectInNote("\nBuy salt")
        cursorAt("> Use a pan")
        press(Key.Enter)
        expectInNote("> Use a pan\n> ")
    }
}

private fun SuiteBuilder.codeTyping() {
    automated("1.17-11", "Typing in a code block keeps every character as typed") {
        openFormatting()
        editor().performTextReplacement(editorText() + "\n```kotlin\ncode\n```\n")
        cursorAt("Weekend arepas")
        clickIcon("Edit code")
        press(Mod + Key.A)
        type(TYPED_CODE)
        click("Save")
        expectInNote("```kotlin\n$TYPED_CODE\n```")
        cursorAt("Weekend arepas")
        type(" ->")
        expectInNote("Weekend arepas ->")
        expectFile(FORMATTING_FILE, containing = TYPED_CODE)
    }
}

private fun CaseScope.openFromMore(item: String) {
    clickIcon("More")
    click(item)
}
