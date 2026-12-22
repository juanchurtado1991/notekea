package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The code review of 2026-12-11: "count notes in Web" added up Projects/Web and Archive/Web, a folder matched as any
 * part of a path. A last name two folders share is asked; a path is the folder at it, or the one whose path ends with
 * those folder names, as whole names.
 */
class CountFolderTest {
    private val count = CountTool(NoteTextCache(FakeNoteContentStore()))

    private val context = ToolContext(
        VAULT,
        listOf(
            "Projects/Web/Site.md",
            "Projects/Web/Shop.md",
            "Archive/Web/Old site.md",
            "Archive/Retro.md",
            "Work/Projects/Mobile/App.md"
        ).map { entry(it) },
        "how many notes are in Web?",
        null
    )

    private suspend fun said(where: String): String = count
        .run(
            ToolCall(
                CountTool.NAME,
                mapOf(CountTool.WHAT to "notes", CountTool.WHERE to where)
            ),
            context
        ).forModel

    @Test
    fun `a folder name two folders share is asked, a folder's path counts that folder alone`() = runTest {
        assertEquals(
            listOf(
                "count: 2 folders are named \"Web\" (Projects/Web, Archive/Web). Call count with the whole " +
                    "path of the one the task means, or with each when it means them all.",
                "count: 2 notes in Projects/Web.",
                "count: 2 notes in Archive."
            ),
            listOf(
                said("Web"),
                said("Projects/Web"),
                said("Archive")
            )
        )
    }

    // The replay of that review matched a folder's whole path or its last name only: "Projects/Mobile" no longer found
    // Work/Projects/Mobile (code review of the replay, 2026-12-21).
    @Test
    fun `the last folder names of a path find their folder, as whole names only`() = runTest {
        assertEquals(
            listOf(
                "count: 1 notes in Projects/Mobile.",
                "count: 5 notes in the vault."
            ),
            listOf(
                said("Projects/Mobile"),
                said("jects/Mobile")
            )
        )
    }
}
