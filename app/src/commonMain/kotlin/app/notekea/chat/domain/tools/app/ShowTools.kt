package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind

/** What the app shows at once, one tool a kind of step (`docs/agent-loop.md`, step 6): the *app* toolset's ends. */
object ShowTools {
    /** The tool that changes the theme: the app's themes are named to the work given it alone. */
    const val SET_THEME = "set_theme"

    /** The tools, [setTheme] changing the theme and saying whether it knows the one named. */
    fun of(setTheme: suspend (String) -> Boolean): List<ShowTool> = listOf(
        ShowTool(
            "open_note",
            "opens a note: its name, and a heading in it to go to when the request names one.",
            ActionKind.OPEN_NOTE,
            listOf(ActionField.NOTE, ActionField.TEXT),
            setOf(ActionField.TEXT)
        ),
        ShowTool(
            "open_today",
            "opens today's daily note.",
            ActionKind.OPEN_TODAY
        ),
        ShowTool(
            "show_search",
            "opens the app's search on these words, for the person to look through.",
            ActionKind.SEARCH,
            listOf(ActionField.TEXT)
        ),
        ShowTool(
            "show_panel",
            "shows a panel: files, outline, related, backlinks, chat, graph, tasks, query or " +
                "bookmarks.",
            ActionKind.SHOW_PANEL,
            listOf(ActionField.PANEL)
        ),
        ShowTool(
            "split_pane",
            "splits the editor in two, side by side.",
            ActionKind.SPLIT_PANE
        ),
        ShowTool(
            "close_other_tabs",
            "closes every tab but the one in front.",
            ActionKind.CLOSE_OTHER_TABS
        ),
        ShowTool(
            "toggle_source",
            "shows the note as written in Markdown, or as it reads again.",
            ActionKind.TOGGLE_SOURCE
        ),
        ShowTool(
            SET_THEME,
            "changes the app's theme: its name (light, dark, or one the person installed).",
            ActionKind.SET_THEME,
            listOf(ActionField.THEME),
            setTheme = setTheme
        )
    )
}
