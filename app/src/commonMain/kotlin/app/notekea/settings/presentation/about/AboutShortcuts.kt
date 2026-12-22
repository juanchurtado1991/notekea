package app.notekea.settings.presentation.about

import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.graphShortcut
import app.notekea.core.platform.domain.settingsShortcut
import app.notekea.core.platform.domain.zoomInShortcut
import app.notekea.core.platform.domain.zoomOutShortcut
import app.notekea.core.platform.domain.zoomResetShortcut
import app.notekea.resources.Res
import app.notekea.resources.about_group_notes
import app.notekea.resources.about_group_workspace
import app.notekea.resources.about_group_writing
import app.notekea.resources.about_shortcut_bold
import app.notekea.resources.about_shortcut_bookmark
import app.notekea.resources.about_shortcut_chat
import app.notekea.resources.about_shortcut_close_tab
import app.notekea.resources.about_shortcut_close_window
import app.notekea.resources.about_shortcut_delete
import app.notekea.resources.about_shortcut_find
import app.notekea.resources.about_shortcut_graph
import app.notekea.resources.about_shortcut_italic
import app.notekea.resources.about_shortcut_new_note
import app.notekea.resources.about_shortcut_next_day
import app.notekea.resources.about_shortcut_next_tab
import app.notekea.resources.about_shortcut_note_link
import app.notekea.resources.about_shortcut_open_note
import app.notekea.resources.about_shortcut_open_selected
import app.notekea.resources.about_shortcut_outline
import app.notekea.resources.about_shortcut_previous_day
import app.notekea.resources.about_shortcut_previous_tab
import app.notekea.resources.about_shortcut_quit
import app.notekea.resources.about_shortcut_rename
import app.notekea.resources.about_shortcut_save
import app.notekea.resources.about_shortcut_search_notes
import app.notekea.resources.about_shortcut_settings
import app.notekea.resources.about_shortcut_side_panel
import app.notekea.resources.about_shortcut_sidebar
import app.notekea.resources.about_shortcut_source
import app.notekea.resources.about_shortcut_split
import app.notekea.resources.about_shortcut_task
import app.notekea.resources.about_shortcut_template
import app.notekea.resources.about_shortcut_today
import app.notekea.resources.about_shortcut_web_link
import app.notekea.resources.about_shortcut_zoom_in
import app.notekea.resources.about_shortcut_zoom_out
import app.notekea.resources.about_shortcut_zoom_reset

/** The keyboard shortcuts in three groups, each ordered from the most used: notes, writing, and the workspace. */
object AboutShortcuts {
    fun groups(conventions: PlatformConventions): List<AboutShortcutGroup> = with(conventions) {
        listOf(
            AboutShortcutGroup(
                Res.string.about_group_notes,
                listOf(
                    AboutShortcut(
                        Res.string.about_shortcut_open_note,
                        quickSwitcherShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_new_note,
                        newNoteShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_search_notes,
                        searchNotesShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_today,
                        todayShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_previous_day,
                        previousDayShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_next_day,
                        nextDayShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_template,
                        templateShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_bookmark,
                        bookmarkShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_graph,
                        graphShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_open_selected,
                        openSelectedShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_rename,
                        renameShortcut
                    ),
                    AboutShortcut(
                        Res.string.about_shortcut_delete,
                        deleteShortcut
                    )
                )
            ),
            writing(conventions),
            workspace(conventions)
        )
    }

    private fun writing(conventions: PlatformConventions) = with(conventions) {
        AboutShortcutGroup(
            Res.string.about_group_writing,
            listOf(
                AboutShortcut(
                    Res.string.about_shortcut_source,
                    toggleSourceShortcut
                ),
                AboutShortcut(Res.string.about_shortcut_find, findShortcut),
                AboutShortcut(Res.string.about_shortcut_bold, boldShortcut),
                AboutShortcut(Res.string.about_shortcut_italic, italicShortcut),
                AboutShortcut(
                    Res.string.about_shortcut_note_link,
                    noteLinkShortcut
                ),
                AboutShortcut(
                    Res.string.about_shortcut_web_link,
                    webLinkShortcut
                ),
                AboutShortcut(
                    Res.string.about_shortcut_task,
                    toggleTaskShortcut
                ),
                AboutShortcut(Res.string.about_shortcut_save, saveShortcut)
            )
        )
    }

    private fun workspace(conventions: PlatformConventions) = with(conventions) {
        AboutShortcutGroup(
            Res.string.about_group_workspace,
            listOf(
                AboutShortcut(
                    Res.string.about_shortcut_sidebar,
                    toggleSidebarShortcut
                ),
                AboutShortcut(
                    Res.string.about_shortcut_side_panel,
                    toggleSidePanelShortcut
                ),
                AboutShortcut(
                    Res.string.about_shortcut_outline,
                    outlineShortcut
                ),
                AboutShortcut(Res.string.about_shortcut_chat, chatShortcut),
                AboutShortcut(
                    Res.string.about_shortcut_close_tab,
                    closeTabShortcut
                ),
                AboutShortcut(
                    Res.string.about_shortcut_close_window,
                    closeWindowShortcut
                ),
                AboutShortcut(Res.string.about_shortcut_quit, quitShortcut),
                AboutShortcut(
                    Res.string.about_shortcut_next_tab,
                    nextTabShortcut
                ),
                AboutShortcut(
                    Res.string.about_shortcut_previous_tab,
                    previousTabShortcut
                ),
                AboutShortcut(
                    Res.string.about_shortcut_split,
                    splitRightShortcut
                ),
                AboutShortcut(
                    Res.string.about_shortcut_settings,
                    settingsShortcut
                ),
                AboutShortcut(Res.string.about_shortcut_zoom_in, zoomInShortcut),
                AboutShortcut(
                    Res.string.about_shortcut_zoom_out,
                    zoomOutShortcut
                ),
                AboutShortcut(
                    Res.string.about_shortcut_zoom_reset,
                    zoomResetShortcut
                )
            )
        )
    }
}
