package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.MenuBarScope
import androidx.compose.ui.window.MenuScope
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.platform.domain.ShortcutModifier
import app.notekea.core.platform.domain.graphShortcut
import app.notekea.core.platform.domain.zoomInShortcut
import app.notekea.core.platform.domain.zoomOutShortcut
import app.notekea.core.platform.domain.zoomResetShortcut
import app.notekea.resources.Res
import app.notekea.resources.about_shortcut_bookmark
import app.notekea.resources.about_shortcut_chat
import app.notekea.resources.about_shortcut_close_tab
import app.notekea.resources.about_shortcut_graph
import app.notekea.resources.about_shortcut_new_note
import app.notekea.resources.about_shortcut_next_tab
import app.notekea.resources.about_shortcut_open_note
import app.notekea.resources.about_shortcut_outline
import app.notekea.resources.about_shortcut_previous_tab
import app.notekea.resources.about_shortcut_search_notes
import app.notekea.resources.about_shortcut_side_panel
import app.notekea.resources.about_shortcut_sidebar
import app.notekea.resources.about_shortcut_split
import app.notekea.resources.about_shortcut_template
import app.notekea.resources.about_shortcut_today
import app.notekea.resources.about_shortcut_zoom_in
import app.notekea.resources.about_shortcut_zoom_out
import app.notekea.resources.about_shortcut_zoom_reset
import app.notekea.resources.about_shortcuts_title
import app.notekea.resources.menu_file
import app.notekea.resources.menu_go
import app.notekea.resources.menu_help
import app.notekea.resources.menu_note
import app.notekea.resources.menu_view
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * macOS's menu bar (redesign extras): File, Note, View, Go and Help, each item the app's own shortcut, shown beside it
 * and doing what pressing it does ([ShortcutDispatcher.trigger]); Help opens the keyboard shortcuts. The app menu's
 * About, Settings and Quit stay the system's ([SystemAppMenu]). Text editing (undo, copy, paste) is the editor's own.
 */
object MacMenuBar {
    @Composable
    fun FrameWindowScope.Menus(
        conventions: PlatformConventions,
        shortcuts: ShortcutDispatcher,
        dialogs: WindowDialogs
    ) {
        MenuBar {
            FileMenu(conventions, shortcuts)
            NoteMenu(conventions, shortcuts)
            ViewMenu(conventions, shortcuts)
            GoMenu(conventions, shortcuts)
            HelpMenu(dialogs)
        }
    }

    @Composable
    private fun MenuBarScope.FileMenu(
        conventions: PlatformConventions,
        shortcuts: ShortcutDispatcher
    ) {
        Menu(stringResource(Res.string.menu_file)) {
            item(
                Res.string.about_shortcut_new_note,
                conventions.newNoteShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_today,
                conventions.todayShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_open_note,
                conventions.quickSwitcherShortcut,
                shortcuts
            )

            Separator()

            item(
                Res.string.about_shortcut_close_tab,
                conventions.closeTabShortcut,
                shortcuts
            )
        }
    }

    @Composable
    private fun MenuBarScope.NoteMenu(
        conventions: PlatformConventions,
        shortcuts: ShortcutDispatcher
    ) {
        Menu(stringResource(Res.string.menu_note)) {
            item(
                Res.string.about_shortcut_template,
                conventions.templateShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_bookmark,
                conventions.bookmarkShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_split,
                conventions.splitRightShortcut,
                shortcuts
            )
        }
    }

    @Composable
    private fun MenuBarScope.ViewMenu(
        conventions: PlatformConventions,
        shortcuts: ShortcutDispatcher
    ) {
        Menu(stringResource(Res.string.menu_view)) {
            item(
                Res.string.about_shortcut_sidebar,
                conventions.toggleSidebarShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_side_panel,
                conventions.toggleSidePanelShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_chat,
                conventions.chatShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_graph,
                conventions.graphShortcut,
                shortcuts
            )

            Separator()

            item(
                Res.string.about_shortcut_zoom_in,
                conventions.zoomInShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_zoom_out,
                conventions.zoomOutShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_zoom_reset,
                conventions.zoomResetShortcut,
                shortcuts
            )
        }
    }

    @Composable
    private fun MenuBarScope.GoMenu(
        conventions: PlatformConventions,
        shortcuts: ShortcutDispatcher
    ) {
        Menu(stringResource(Res.string.menu_go)) {
            item(
                Res.string.about_shortcut_search_notes,
                conventions.searchNotesShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_outline,
                conventions.outlineShortcut,
                shortcuts
            )

            Separator()

            item(
                Res.string.about_shortcut_next_tab,
                conventions.nextTabShortcut,
                shortcuts
            )

            item(
                Res.string.about_shortcut_previous_tab,
                conventions.previousTabShortcut,
                shortcuts
            )
        }
    }

    @Composable
    private fun MenuBarScope.HelpMenu(dialogs: WindowDialogs) {
        Menu(stringResource(Res.string.menu_help)) {
            Item(
                stringResource(Res.string.about_shortcuts_title),
                onClick = { dialogs.shown = WindowDialog.ABOUT }
            )
        }
    }

    @Composable
    private fun MenuScope.item(
        label: StringResource,
        shortcut: Shortcut,
        shortcuts: ShortcutDispatcher
    ) {
        Item(
            stringResource(label),
            shortcut = keyShortcutOf(shortcut),
            onClick = { shortcuts.trigger(shortcut) }
        )
    }

    private fun keyShortcutOf(shortcut: Shortcut): KeyShortcut = with(shortcut.modifiers) {
        KeyShortcut(
            shortcut.key.composeKey(),
            ShortcutModifier.CONTROL in this,
            ShortcutModifier.COMMAND in this,
            ShortcutModifier.ALT in this,
            ShortcutModifier.SHIFT in this
        )
    }
}
