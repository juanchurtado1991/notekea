package app.notekea.feature.chat.domain.actions

enum class ActionKind(
    val written: String,
    val needs: Set<ActionField> = emptySet(),
    val isWriting: Boolean = false,
    val isOrganizing: Boolean = false,
    val isComposed: Boolean = false,
    val isMemory: Boolean = false,
    val isOnNote: Boolean = false
) {
    FIND_NOTES("find", setOf(ActionField.REQUEST)),
    SHOW_TASKS("tasks"),
    LIST_UNTAGGED("list_untagged"),
    LIST_BROKEN_LINKS("list_broken_links"),

    OPEN_NOTE("open_note", setOf(ActionField.NOTE)),
    OPEN_TODAY("open_today"),
    SEARCH("show_search", setOf(ActionField.TEXT)),
    SHOW_PANEL("show_panel", setOf(ActionField.PANEL)),
    SPLIT_PANE("split_pane"),
    CLOSE_OTHER_TABS("close_other_tabs"),
    TOGGLE_SOURCE("toggle_source"),
    SET_THEME("set_theme", setOf(ActionField.THEME)),

    CREATE_NOTE(
        "create_note",
        setOf(ActionField.TITLE),
        true,
        isComposed = true
    ),
    WRITE_FROM_NOTES(
        "write_note",
        setOf(ActionField.TITLE, ActionField.TEXT),
        true,
        isComposed = true
    ),

    CREATE_CHART(
        "make_chart",
        setOf(ActionField.TITLE, ActionField.TEXT),
        true,
        isComposed = true
    ),

    MAKE_CARDS("make_cards", isWriting = true, isComposed = true, isOnNote = true),

    CLIP_URL(
        "clip",
        setOf(ActionField.URL),
        true,
        isComposed = true
    ),

    NOTES_FROM_TEXT(
        "notes_from_text",
        setOf(ActionField.FOLDER),
        true,
        isComposed = true
    ),
    APPEND_TEXT("append", setOf(ActionField.TEXT), true),
    SET_PROPERTY(
        "set_property",
        setOf(ActionField.PROPERTY, ActionField.VALUE),
        true,
        isOnNote = true
    ),
    ADD_TAG("add_tag", setOf(ActionField.TAG), true, isOnNote = true),
    ADD_TASK("add_task", setOf(ActionField.TEXT), true),
    COMPLETE_TASK(
        "complete_task",
        setOf(ActionField.NOTE, ActionField.TEXT),
        true
    ),
    CHANGE_LINE(
        "change_line",
        setOf(ActionField.NOTE, ActionField.TEXT, ActionField.LINE),
        true
    ),

    REMOVE_LINE(
        "remove_line",
        setOf(ActionField.NOTE, ActionField.LINE),
        true
    ),

    REWRITE_NOTE(
        "rewrite_note",
        setOf(ActionField.NOTE, ActionField.TEXT),
        true,
        isComposed = true
    ),
    LINK_NOTES(
        "link",
        setOf(ActionField.NOTE, ActionField.TARGET),
        true
    ),
    BOOKMARK("bookmark", isWriting = true, isOnNote = true),

    CREATE_FOLDER(
        "create_folder",
        setOf(ActionField.FOLDER),
        isOrganizing = true
    ),
    RENAME(
        "rename",
        setOf(ActionField.TITLE),
        isOrganizing = true,
        isOnNote = true
    ),
    MOVE("move", setOf(ActionField.TARGET), isOrganizing = true, isOnNote = true),
    TRASH("trash", isOrganizing = true, isOnNote = true),

    REMEMBER(
        "remember",
        setOf(ActionField.TEXT),
        true,
        isMemory = true
    ),
    FORGET("forget", setOf(ActionField.TEXT), true, isMemory = true);

    val isConfirmed: Boolean get() = isWriting || isOrganizing

    companion object {
        val ONE_NEW_NOTE = setOf(CREATE_NOTE, WRITE_FROM_NOTES)

        val INTO_TODAY = setOf(APPEND_TEXT, ADD_TASK)

        val NEW_NOTES = ONE_NEW_NOTE + NOTES_FROM_TEXT

        val ONE_NEW_FILE = ONE_NEW_NOTE + CREATE_CHART

        val NEW_FILES = NEW_NOTES + CREATE_CHART
    }
}
