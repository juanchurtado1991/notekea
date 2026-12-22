package app.notekea.core.platform.domain

/**
 * Everything that differs between operating systems, resolved once at startup, so no caller checks the system itself.
 */
data class PlatformConventions(
    val operatingSystem: OperatingSystem,
    val primaryModifier: ShortcutModifier,
    val openFolderShortcut: Shortcut,
    val quitShortcut: Shortcut,
    val newNoteShortcut: Shortcut,
    val renameShortcut: Shortcut,
    val openSelectedShortcut: Shortcut,
    val deleteShortcut: Shortcut,
    val toggleSidebarShortcut: Shortcut,
    val saveShortcut: Shortcut,
    val findShortcut: Shortcut,
    val toggleSourceShortcut: Shortcut,
    val quickSwitcherShortcut: Shortcut,
    val searchNotesShortcut: Shortcut,
    val toggleTaskShortcut: Shortcut,
    val boldShortcut: Shortcut,
    val italicShortcut: Shortcut,
    val noteLinkShortcut: Shortcut,
    val webLinkShortcut: Shortcut,
    val pasteShortcut: Shortcut,
    val toggleSidePanelShortcut: Shortcut,
    val outlineShortcut: Shortcut,
    val chatShortcut: Shortcut,
    val todayShortcut: Shortcut,
    val previousDayShortcut: Shortcut,
    val nextDayShortcut: Shortcut,
    val closeTabShortcut: Shortcut,
    val closeWindowShortcut: Shortcut,
    val nextTabShortcut: Shortcut,
    val previousTabShortcut: Shortcut,
    val splitRightShortcut: Shortcut,
    val templateShortcut: Shortcut,
    val bookmarkShortcut: Shortcut,
    /** `Mod+1` to `Mod+9`: the first tabs, the last one for 9. */
    val goToTabShortcuts: List<Shortcut>,
    val dialogButtonOrder: DialogButtonOrder,
    val appDataDirectory: String,
    val homeDirectory: String,
    /** A hidden second delete key in the notes list: Backspace on macOS, whose Delete key it is. */
    val alternateDeleteShortcut: Shortcut?
)
