@file:OptIn(ExperimentalTestApi::class)

package app.notekea.smokerun

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import java.io.File

private const val INDEX_MILLIS = 240_000L
private const val MILLIS = 1_000L
private const val MODEL_LET_GO_SECONDS = 200L
private const val NEW_NOTE = "Memory run note.md"
private const val NEW_NOTE_TEXT = "# Memory run note\n\nA new note, for the index to read while the app runs.\n"
private const val READY = "ready to search"
private const val RECENT = "Recent"
private const val SWITCH_VAULT = "Open another vault"

/**
 * The steps of an index memory run, each followed by a sample of [run]'s memory named after it: the first indexing of
 * [vault], whose [notes] end up ready to search, a search with the model loading and one with it loaded, the model let
 * go when idle, one note added and indexed, the app idle, and the vault left and opened again.
 */
internal fun ComposeUiTest.measureIndexing(
    app: SmokeRunApp,
    run: String,
    vault: String,
    notes: Int,
    search: Pair<String, String>
) {
    waitForText("$notes notes $READY", true, INDEX_MILLIS)

    SmokeRunReport.sample(run, "first-index")

    searchText(app, search.first, search.second)

    SmokeRunReport.sample(run, "search")

    searchText(app, search.first, search.second)

    SmokeRunReport.sample(run, "search-again")

    if (SmokeRunReport.idleSeconds > 0) {
        Thread.sleep(MODEL_LET_GO_SECONDS * MILLIS)
        SmokeRunReport.sample(run, "model-let-go")
        searchText(app, search.first, search.second)
        SmokeRunReport.sample(run, "search-after-let-go")
    }

    File(app.vaultPath(vault), NEW_NOTE).writeText(NEW_NOTE_TEXT)

    waitForText("${notes + 1} notes $READY", true, INDEX_MILLIS)

    SmokeRunReport.sample(run, "note-indexed")

    idle(run)
    leaveVault()
    waitForText(RECENT)

    SmokeRunReport.sample(run, "vault-closed")

    onNode(hasText(vault)).performClick()

    waitForText(READY, true, INDEX_MILLIS)

    SmokeRunReport.sample(run, "reopened")
}
