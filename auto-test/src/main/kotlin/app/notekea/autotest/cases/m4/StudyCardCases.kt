package app.notekea.autotest.cases.m4

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import app.notekea.autotest.cases.m1.FORMATTING
import app.notekea.autotest.cases.m1.FORMATTING_FILE
import app.notekea.autotest.cases.m1.FORMATTING_TEXT
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlaygroundNote
import app.notekea.core.presentation.TestTags
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder

private const val QUESTION = "What do I buy for arepas"
private const val ANSWER = "Corn flour"

/**
 * Study cards of the developer's PR B (2026-12-05): one written by hand from the editor's More menu, and the cards of
 * a whole folder made from the tree's menu by the chat.
 */
internal fun SuiteBuilder.studyCardCases() {
    automated(
        "4.6-05",
        "More › Study card adds a card written by hand at the note's end"
    ) {
        openPlaygroundNote(FORMATTING, FORMATTING_TEXT)
        clickIcon("More")
        click("Study card")
        expectText("New study card")
        ui.onNodeWithTag(testTag = TestTags.CARD_QUESTION).performTextInput(QUESTION)
        ui.onNodeWithTag(testTag = TestTags.CARD_ANSWER).performTextInput(ANSWER)
        click("Add card")
        expectFile(FORMATTING_FILE, containing = "#flashcards")
        expectFile(FORMATTING_FILE, containing = "$QUESTION::$ANSWER")
    }

    manual("4.6-06", ManualReason.COSTLY) {
        prepare(PLAYGROUND)
        title("Hacer tarjetas de estudio de una carpeta las propone nota por nota en el chat")

        steps(
            "1. Con un modelo de chat, abre la Playground Vault.\n2. En el árbol, haz clic " +
                "derecho en la carpeta Recipes y elige Make study cards.\n3. Cuando aparezca la " +
                "tarjeta del cambio, haz clic en Do it."
        )

        expected(
            "El chat se abre con el pedido de la carpeta escrito como mensaje y dice que está " +
                "escribiendo; la tarjeta lista las tarjetas de cada nota de Recipes que tiene algo " +
                "que estudiar (una nota sin nada que estudiar queda fuera) y Do it las agrega al " +
                "final de cada nota, bajo Flashcards."
        )
    }
}
