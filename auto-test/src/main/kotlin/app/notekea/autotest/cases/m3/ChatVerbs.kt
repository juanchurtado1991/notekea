package app.notekea.autotest.cases.m3

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import app.notekea.autotest.cases.m1.AREPAS_FLOUR
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.cases.m1.openPlaygroundNote
import app.notekea.autotest.left
import app.notekea.autotest.notekea
import app.notekea.autotest.pressInWindow
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.nodes
import java.nio.file.Files
import kotlin.time.Duration.Companion.minutes

private val HEADER = Regex("^(Scope|Outcome|Step): ")

// What the transcript adds under a reply, in English whatever the reply is in.
private val ADDED = Regex("^(Offered|Page): ")
internal const val QUESTION_FIELD = "Ask about your notes…"
internal const val NOT_FOUND = "I couldn't find this in your notes."
internal const val WATER = "How much water does the arepa dough take?"
internal const val REST = "How long does the dough rest?"
internal const val CHECKLIST = "What is in the packing checklist?"
internal const val SPANISH = "Spanish"
internal const val SUMMARY = "Summarize my Lisbon trip"
private const val STOP = "Stop"
private const val MORE = "More"
private const val COPY_CHAT = "Copy chat"
private const val AREPAS_NOTE = "$PLAYGROUND/Recipes/Arepas.md"
private const val START_MILLIS = 10_000L

// A reply on a laptop's CPU: searching, reading and writing take minutes at worst.
private const val REPLY_MILLIS = 4L * 60_000L

/** How long a case that asks the model a few times may take. */
internal val MODEL_CASE_TIMEOUT = 15.minutes

/**
 * Puts the machine's chat model in use, opens the Playground Vault, with Recipes/Arepas when [withArepas], and shows
 * the chat (Mod+L), its question field ready.
 */
internal fun CaseScope.openChat(withArepas: Boolean = true) {
    notekea().useChatModel()

    if (withArepas) {
        openPlaygroundNote("Arepas", AREPAS_FLOUR)
    } else {
        openPlayground()
    }

    pressInWindow(Mod + Key.L)
    expectText(QUESTION_FIELD)
}

/** Asks [question] in the chat's field and waits until its reply is whole (the Stop button is Send again). */
internal fun CaseScope.ask(question: String) {
    send(question)
    awaitReply()
}

/** Types [question] in the chat's field and sends it with Enter, without waiting for the reply. */
internal fun CaseScope.send(question: String) {
    clickIcon(QUESTION_FIELD)
    type(question)
    press(Key.Enter)
}

/** Waits until a reply is being written: the field's button turned into Stop. */
internal fun CaseScope.awaitReplyStart(running: String = STOP) {
    waitFor("expected a reply to start, none did", START_MILLIS) { isRunning(running) }
}

/**
 * Waits until the reply being written ends (the field's button, [running] meanwhile, is back): the model can take
 * minutes on a laptop.
 */
internal fun CaseScope.awaitReply(running: String = STOP) {
    step("Wait for the reply")

    // A reply starts at once; one that ended before the first look has nothing to wait for.
    runCatching { awaitReplyStart(running) }

    waitFor("expected the reply to end, it was still being written", REPLY_MILLIS) {
        !isRunning(running)
    }

    ui.waitForIdle()
}

/** Opens the chat's ⋯ menu: the rightmost More, as the editor's toolbar has one too. */
internal fun CaseScope.chatMenu() {
    step("Click the chat's More button")
    val chats = ui.nodes(hasContentDescription(MORE)).maxByOrNull { it.left() }
        ?: throw CaseFailure("expected the chat's More button, it did not appear")

    chats.clickWhenStill()
}

private fun CaseScope.isRunning(running: String): Boolean = ui
    .onAllNodes(hasContentDescription(running))
    .fetchSemanticsNodes()
    .isNotEmpty()

/** Copy chat (⋯ at the chat's top right): the conversation as the clipboard gets it, to check what was replied. */
internal fun CaseScope.copiedChat(): String {
    val clipboard = notekea().clipboard
    val before = clipboard.copies
    chatMenu()
    click(COPY_CHAT)

    waitFor("expected Copy chat to copy the chat, it did not", START_MILLIS) { clipboard.copies > before }

    return requireNotNull(clipboard.copied)
}

/** Fails unless [chat] (a [copiedChat]) holds one of [texts], in any case: the words a model picks vary. */
internal fun expectInChat(chat: String, vararg texts: String) {
    val holds = texts.any { chat.contains(it, true) }

    if (!holds) {
        throw CaseFailure(
            "expected the chat to say ${texts.joinToString(
                " or "
            ) { "\"$it\"" }}, it said:\n$chat"
        )
    }
}

/**
 * Fails unless [reply] (a [replyTo]) states [amount] of [unit], and no figure that Recipes/Arepas does not have: "2 1/2
 * or 9 cups" is not an answer of two and a half.
 */
internal fun CaseScope.expectAmount(reply: String, amount: Double, unit: String) {
    val said = ownWordsOf(reply)
    val invented = StatedFigures.of(said) - amount - StatedFigures.of(Files.readString(file(AREPAS_NOTE)))

    if (amount !in StatedFigures.of(said, unit) || invented.isNotEmpty()) {
        throw CaseFailure("expected $amount $unit and no figure its note does not have, it said:\n$reply")
    }
}

/** The language of [reply] (a [replyTo]), told by its own words: its question's and its sources' are not. */
internal fun languageOf(reply: String): String? = WrittenLanguage.of(
    ownWordsOf(reply).lines().filterNot { ADDED.containsMatchIn(it) }.joinToString("\n")
)

// What the reply itself says, between the transcript's header lines and its sources, which are the notes' words.
private fun ownWordsOf(reply: String): String = reply
    .substringBefore(delimiter = "\nSources:")
    .lines()
    .filterNot { line -> line.startsWith("##") || HEADER.containsMatchIn(line) }
    .joinToString("\n")

/**
 * Fails unless [reply] is written in [language] ("Spanish"). One that [isShort] ("2 1/2 tazas de agua") may tell none,
 * and fails only when it tells another.
 */
internal fun expectLanguage(reply: String, language: String, isShort: Boolean = false) {
    val written = languageOf(reply)
    val isUntold = isShort && written == null

    if (written != language && !isUntold) {
        throw CaseFailure("expected the chat to answer in $language, it answered in $written:\n$reply")
    }
}

/** The reply to [question] in [chat] (a [copiedChat]): its part of the transcript, up to the next question. */
internal fun replyTo(chat: String, question: String): String {
    val start = chat.indexOf("## $question")
    if (start < 0) throw CaseFailure("expected the chat to hold \"$question\", it did not:\n$chat")

    val end = chat.indexOf(
        "\n## ",
        start + 1
    )

    return if (end < 0) chat.substring(start) else chat.substring(start, end)
}

/** Fails unless every source of [reply] (a [replyTo]) is a note of [folder] (`"Recipes/"`). */
internal fun expectOnlyFrom(reply: String, folder: String) {
    val sources = reply.lines().filter { SOURCE_LINE.matches(it) }

    if (sources.isEmpty()) throw CaseFailure("expected the reply to cite its notes, it cited none:\n$reply")

    val outside = sources.filterNot {
        SOURCE_LINE
            .find(input = it)
            ?.groupValues
            ?.get(1)
            ?.startsWith(folder) == true
    }

    if (outside.isNotEmpty()) throw CaseFailure("expected only notes of $folder, it cited $outside")
}

private val SOURCE_LINE = Regex("""^\[\d+] ([^:]+):.*""")

/** Fails unless one of [texts] is on screen, in part of a text: the words a model picks vary. */
internal fun CaseScope.expectAnyText(vararg texts: String) {
    step("Expect one of ${texts.joinToString()}")

    val isShown = texts.any { text ->
        ui
            .onAllNodes(
                hasText(text, true, true)
            ).fetchSemanticsNodes()
            .isNotEmpty()
    }

    if (!isShown) throw CaseFailure("expected the reply to say ${texts.joinToString(" or ")}")
}
