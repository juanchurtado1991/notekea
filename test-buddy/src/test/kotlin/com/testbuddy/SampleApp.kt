package com.testbuddy

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.scrollBy
import androidx.compose.ui.semantics.scrollToIndex
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.verticalScrollAxisRange
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.nio.file.Files

/**
 * A tiny app for Test Buddy's own tests: a note read from the case's data, a field to edit it, Mod+S and a button that
 * save it (the button a moment later, as apps save in the background), a counter and a long list.
 */
@Composable
internal fun SampleApp(folders: CaseFolders) {
    SampleColumn(folders)
}

@Composable
private fun SampleColumn(folders: CaseFolders) {
    val note = folders.data.resolve("notes/draft.txt")

    var text by remember { mutableStateOf(Files.readString(note)) }

    var clicks by remember { mutableStateOf(0) }

    var saveLater by remember { mutableStateOf(false) }

    LaunchedEffect(saveLater) {
        if (saveLater) {
            delay(500)
            Files.writeString(note, text)
            saveLater = false
        }
    }

    Column(
        Modifier
            .verticalScroll(
                state = rememberScrollState()
            ).onPreviewKeyEvent { event ->
                val isSave =
                    event.type == KeyEventType.KeyDown &&
                        event.key == Key.S &&
                        (event.isCtrlPressed || event.isMetaPressed)

                if (isSave) Files.writeString(note, text)
                isSave
            }
    ) {
        BasicTextField(
            text,
            { text = it }
        )

        // A hidden twin first, as a panel being replaced keeps its text: clicks must reach the button on screen.
        Box(Modifier.size(0.dp)) {
            Button({}) { Text("Clicked $clicks times") }
        }

        Button({
            clicks++
        }) { Text("Clicked $clicks times") }

        Button({ saveLater = true }) { Text("Save later") }

        LateText()

        Button(
            { clicks += 10 },
            Modifier.semantics { contentDescription = "Add ten" }
        ) { Text("+10") }

        if (clicks > 0) Text("Hello again")
        LinkAndMenu()

        LazyColumn(Modifier.height(200.dp)) {
            items(100) { Text("Row $it") }
        }

        FarText()
    }
}

/** A button whose text shows a moment after the click, for what can only be caught by watching for a while. */
@Composable
private fun LateText() {
    var clicked by remember { mutableStateOf(false) }

    var shows by remember { mutableStateOf(false) }

    LaunchedEffect(clicked) {
        if (clicked) {
            // On the real clock, not the test's, which skips a delay as soon as the app is idle. Long enough that a
            // slow runner's click (Windows CI took over 300 ms) ends before it shows, well under the 2 s watch.
            withContext(Dispatchers.Default) { delay(1_000) }
            shows = true
        }
    }

    Button({ clicked = true }) { Text("Fail later") }

    if (shows) Text("Something failed")
}

/**
 * A list with no text in it whose one screen of scrolling takes [scrollMillis] of the real clock, as a long one does on
 * a slow machine, while "Loaded meanwhile" shows above it.
 */
@Composable
internal fun SlowListApp(scrollMillis: Long) {
    var scrolled by remember { mutableStateOf(0f) }

    Column(Modifier.verticalScroll(rememberScrollState())) {
        if (scrolled > 0f) Text("Loaded meanwhile")
        SlowList(scrollMillis, { scrolled }) { scrolled = 1f }
    }
}

/** A list tagged [LATE_LIST] whose hundred rows load after [loadMillis] of the real clock, above a [SlowList]. */
@Composable
internal fun LateListApp(loadMillis: Long, scrollMillis: Long) {
    var rows by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) { delay(loadMillis) }
        rows = 100
    }

    Column {
        LazyColumn(Modifier.height(200.dp).testTag(LATE_LIST)) {
            items(rows) { Text("Row $it") }
        }

        SlowList(scrollMillis, { 0f }) {}
    }
}

internal const val LATE_LIST = "late-list"

@Composable
private fun SlowList(
    scrollMillis: Long,
    scrolled: () -> Float,
    onScroll: () -> Unit
) {
    Box(
        Modifier.size(100.dp).semantics {
            verticalScrollAxisRange = ScrollAxisRange(scrolled, { 1f })
            scrollToIndex { true }

            scrollBy { _, _ ->
                Thread.sleep(scrollMillis)
                onScroll()
                true
            }
        }
    )
}

/** A link inside a sentence, for clickWords, and a text with a right-click menu, for rightClick. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LinkAndMenu() {
    var linked by remember { mutableStateOf(false) }

    Text(
        buildAnnotatedString {
            append("Read the ")
            withLink(LinkAnnotation.Clickable("guide") { linked = true }) { append("guide") }
            append(" before you start, it is long enough to need a precise click on its words.")
        }
    )

    if (linked) Text("Guide opened")

    var menu by remember { mutableStateOf(false) }

    Text(
        if (menu) "Menu open" else "Right-click me",
        Modifier.onPointerEvent(PointerEventType.Press) {
            if (it.buttons.isSecondaryPressed) menu = true
        }
    )
}

/** A text far below the window, in the scrolling column, for clickWords to scroll to. */
@Composable
private fun FarText() {
    var clicked by remember { mutableStateOf(false) }

    Spacer(Modifier.height(1200.dp))

    Text(
        buildAnnotatedString {
            append("A line ")

            withLink(
                LinkAnnotation.Clickable("far") { clicked = true }
            ) { append("far below") }

            append(" the window.")
        }
    )

    if (clicked) Text("Far text clicked")
}
