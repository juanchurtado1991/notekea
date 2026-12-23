package app.notekea.chat.domain.tools

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.tools.app.ShowTools
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.lookup.FindTool
import app.notekea.chat.domain.tools.lookup.TasksTool
import kotlin.test.Test
import kotlin.test.assertEquals

/** A result and a refusal name a tool as the model calls it: under a second name it called one that is not there. */
class ToolNamesTest {
    @Test
    fun `an action is told of by the name of its tool`() {
        val tools = listOf(
            ActionKind.FIND_NOTES to FindTool.NAME,
            ActionKind.SHOW_TASKS to TasksTool.NAME,
            ActionKind.CREATE_NOTE to ChangeTools.createNote.name,
            ActionKind.WRITE_FROM_NOTES to ChangeTools.writeNote.name,
            ActionKind.NOTES_FROM_TEXT to ChangeTools.notesFromText.name,
            ActionKind.CREATE_CHART to ChangeTools.makeChart.name,
            ActionKind.MAKE_CARDS to ChangeTools.makeCards.name,
            ActionKind.CLIP_URL to ChangeTools.clip.name,
            ActionKind.APPEND_TEXT to ChangeTools.append.name,
            ActionKind.LINK_NOTES to ChangeTools.link.name,
            ActionKind.ADD_TAG to ChangeTools.addTag.name,
            ActionKind.ADD_TASK to ChangeTools.addTask.name,
            ActionKind.COMPLETE_TASK to ChangeTools.completeTask.name,
            ActionKind.SET_PROPERTY to ChangeTools.setProperty.name,
            ActionKind.CHANGE_LINE to ChangeTools.changeLine.name,
            ActionKind.REWRITE_NOTE to ChangeTools.rewriteNote.name,
            ActionKind.BOOKMARK to ChangeTools.bookmark.name,
            ActionKind.CREATE_FOLDER to ChangeTools.createFolder.name,
            ActionKind.RENAME to ChangeTools.rename.name,
            ActionKind.MOVE to ChangeTools.move.name,
            ActionKind.TRASH to ChangeTools.trash.name
        )

        assertEquals(
            tools.map { it.second },
            tools.map { it.first.written }
        )
    }

    @Test
    fun `what is shown at once is told of by the name of its tool`() {
        val shown = listOf(
            ActionKind.OPEN_NOTE,
            ActionKind.OPEN_TODAY,
            ActionKind.SEARCH,
            ActionKind.SHOW_PANEL,
            ActionKind.SPLIT_PANE,
            ActionKind.CLOSE_OTHER_TABS,
            ActionKind.TOGGLE_SOURCE
        ).map { it.written }

        val names = ShowTools.of { false }.map { it.name }

        assertEquals(
            emptyList<String>(),
            shown - names.toSet()
        )
    }
}
