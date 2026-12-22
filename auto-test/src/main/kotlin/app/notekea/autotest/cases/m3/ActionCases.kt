package app.notekea.autotest.cases.m3

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.ChatModels
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.cases.m2.openQueryTable
import app.notekea.autotest.cases.m4.AI_MODEL_INTRO
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

private const val TASKS = "what tasks are open?"
private const val WEEK_TASKS = "¿qué tareas hay esta semana?"
private const val CALL = "create a note Call with Ana in Projects, status draft"
private const val CALL_NOTE = "$PLAYGROUND/Projects/Call with Ana.md"
private const val DESCRIBE = "Describe what you want, like books I rated 4 or more…"
private const val MORE_THAN = "more than"
private const val RATING_EN = "notes with a rating of 4 or more"
private const val RATING_ES = "notas con calificación de más de 3"

/**
 * The cases of 3.8 and 3.9 (`MVP_SMOKE_TEST.md`): plain-word queries and actions, with a chat model on the machine
 * ([ChatModels]); the actions that change notes are in `ActionChangeCases.kt`.
 */
fun SuiteBuilder.actionCases() {
    describeQuery()
    describeWithoutModel()
    chatLists()
    noteFromTemplate()
    summaryOfNotes()
    notesFromText()
    actionChangeCases()
}

private fun SuiteBuilder.describeQuery() {
    automated(
        "3.8-01",
        "The Kanban tab fills its rules from plain words, in English or Spanish",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        openQueryTable()

        listOf(RATING_EN, RATING_ES).forEach { request ->
            clickIcon(DESCRIBE)
            clearText()
            type(request)
            press(Key.Enter)
            awaitReply("Filling the rules…")
            expectText(MORE_THAN)
            expectText("3")
            expectText("Properties practice")
            clickIcon("Remove filter")
            expectNoText(MORE_THAN)
        }

        clickIcon(DESCRIBE)
        clearText()
        type("notes by price")
        press(Key.Enter)
        awaitReply("Filling the rules…")

        expectText("No note has a property “price”", true)
    }
}

// The developer, 2026-12-18: with no model that can answer, the field took a description anyway.
private fun SuiteBuilder.describeWithoutModel() {
    automated(
        "3.8-03",
        "Without a chat model the Kanban tab says describing needs one, and Choose a model opens AI model"
    ) {
        openPlayground()
        clickIcon("Kanban")
        expectText("Describing filters in words needs an AI model.")
        expectNoText(DESCRIBE)
        click("Choose a model")
        expectText(AI_MODEL_INTRO, true)
    }
}

private fun SuiteBuilder.chatLists() {
    automated(
        "3.8-02",
        "The chat lists open tasks, and says when none match",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask(TASKS)
        val tasks = replyTo(copiedChat(), TASKS)
        expectInChat(tasks, "Packing checklist")
        expectInChat(tasks, "Reading list")
        expectText(" tasks", true)
        click("Packing checklist")
        expectText("Rain jacket", true)
        ask(WEEK_TASKS)
        expectText("Ninguna tarea pendiente coincide.")
    }
}

private fun SuiteBuilder.noteFromTemplate() {
    automated(
        "3.9-01",
        "A note is proposed, cancelled, done and undone",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask(CALL)
        expectText("Notekea will:")
        expectText("Create note")
        expectText("Set property")
        click("Cancel")
        expectText("Cancelled. Nothing was changed.")
        expectNoFile(CALL_NOTE)
        ask(CALL)
        click("Do it")
        expectFile(CALL_NOTE, containing = "status: draft")
        click("Undo")
        expectNoFile(CALL_NOTE)
    }
}

private fun SuiteBuilder.summaryOfNotes() {
    manual("3.9-02", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("Un resumen de varias notas es útil y a su medida")

        steps(
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba) con un " +
                "modelo de chat en uso y pulsa Ctrl+L (Cmd+L en macOS).\n2. Pide write a summary " +
                "of my Travel notes in a new note called Travel summary, lee la tarjeta y haz " +
                "clic en Do it.\n3. Lee la nota nueva y luego haz clic en Undo."
        )

        expected(
            "La tarjeta nombra Lisbon trip y Packing checklist y muestra el principio del " +
                "resumen. La nota tiene encabezados, listas y enlaces a ambas, no dice nada que " +
                "ellas no digan, y se lee bien. Undo la quita."
        )
    }
}

private fun SuiteBuilder.notesFromText() {
    manual("3.9-03", ManualReason.EYES) {
        prepare(PLAYGROUND)
        title("Un texto pegado se convierte en una carpeta de notas enlazadas")

        steps(
            "1. En Notekea, abre la Playground Vault (mira DATOS DE PRUEBA arriba) con un " +
                "modelo de chat en uso y pulsa Ctrl+L (Cmd+L en macOS).\n2. Escribe Créame notas " +
                "a partir de este texto: y pega cinco párrafos de cualquier artículo en español, " +
                "envíalo y haz clic en Hacerlo.\n3. Abre la carpeta que creó y lee sus notas; " +
                "luego haz clic en Deshacer."
        )

        expected(
            "La tarjeta muestra una carpeta con una nota índice y una nota por tema. Cada " +
                "nota conserva los datos de su parte, con formato de encabezados, negrita y " +
                "listas, en español, y el índice las enlaza todas. Deshacer quita las notas de " +
                "la carpeta."
        )
    }
}
