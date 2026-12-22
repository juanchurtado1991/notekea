package app.notekea.autotest.cases.m4

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.ChatModels
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.cases.m3.MODEL_CASE_TIMEOUT
import app.notekea.autotest.notekea
import com.testbuddy.SuiteBuilder
import java.nio.file.Files

private const val CARDS = "Rivers.md"
private const val QUESTION = "Longest river of Portugal"
private const val ANSWER = "Tagus"
private const val RIGHT = "Right!"

/**
 * With a chat model a study card is a multiple choice question (the developer's design of 2026-11-13): its answer
 * among three the model wrote; the right one chosen and Enter schedule it as Good.
 */
internal fun SuiteBuilder.studyChoiceCases() {
    automated(
        "4.6-03",
        "With a chat model a study card offers four options, and the right one with Enter is Good",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        Files.writeString(file("$PLAYGROUND/$CARDS"), "# Rivers\n\n#flashcards\n\n$QUESTION::$ANSWER\n")
        notekea().useChatModel()
        openPlayground()
        clickIcon("Study cards")
        expectText(QUESTION, true)
        expectText("D")
        expectNoText("Show answer")
        click(ANSWER)
        expectText(RIGHT)
        press(Key.Enter)
        expectText("All done for today", true)
        expectFile("$PLAYGROUND/$CARDS", containing = ",3,250-->")
    }
}
