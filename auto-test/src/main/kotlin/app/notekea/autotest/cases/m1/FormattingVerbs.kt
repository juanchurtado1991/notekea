package app.notekea.autotest.cases.m1

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import app.notekea.autotest.editableText
import app.notekea.autotest.noteText
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.WindowSize

internal const val FORMATTING = "Formatting practice"
internal const val FORMATTING_TEXT = "Plain text to format with the toolbar"
internal const val FORMATTING_FILE = "$PLAYGROUND/Editor/Formatting practice.md"

// Wide enough for every toolbar button outside More, with the sidebar and side panel shown.
internal val WIDE_WINDOW = WindowSize(1700, 900)

internal fun CaseScope.openFormatting() {
    openPlaygroundNote(FORMATTING, FORMATTING_TEXT)
}

internal fun CaseScope.editor(part: String = FORMATTING_TEXT): SemanticsNodeInteraction = noteText(part)

internal fun CaseScope.editorText(part: String = FORMATTING_TEXT): String = editor(part).editableText()

internal fun CaseScope.select(words: String, part: String = FORMATTING_TEXT) {
    val start = indexOf(words, part)

    selectRange(TextRange(start, start + words.length), part)
}

internal fun CaseScope.cursorAt(
    words: String,
    before: Boolean = false,
    part: String = FORMATTING_TEXT
) {
    val start = indexOf(words, part)

    selectRange(TextRange(if (before) start else start + words.length), part)
}

internal fun CaseScope.cursorAtEnd(part: String = FORMATTING_TEXT) {
    selectRange(TextRange(editorText(part).length), part)
}

internal fun CaseScope.expectInNote(text: String, part: String = FORMATTING_TEXT) {
    val holds = runCatching {
        ui.waitUntil(timeoutMillis = waitMillis) {
            runCatching {
                text in editorText(part)
            }.getOrDefault(false)
        }
    }.isSuccess

    if (!holds) {
        throw CaseFailure("expected the note to hold \"$text\", it reads \"${editorText(part)}\"")
    }
}

internal fun CaseScope.expectSelected(words: String, part: String = FORMATTING_TEXT) {
    val node = editor(part).fetchSemanticsNode().config
    val range = node[SemanticsProperties.TextSelectionRange]
    val selected = node[SemanticsProperties.EditableText].text.substring(range.min, range.max)

    if (selected != words) {
        throw CaseFailure("expected \"$words\" selected, \"$selected\" is")
    }
}

private fun CaseScope.indexOf(words: String, part: String): Int {
    val index = editorText(part = part).indexOf(words)
    if (index < 0) throw CaseFailure("expected \"$words\" in the note, it is not there")
    return index
}

private fun CaseScope.selectRange(range: TextRange, part: String) {
    val field = editor(part)
    field.clickWhenStill()
    field.performTextInputSelection(range)
    ui.waitForIdle()
}
