package app.notekea.chat.domain.actions

/**
 * What the chat can do for a request, under the name of the tool that does it ([written]); [needs] are the fields a
 * step fills. Showing is done at once; writing ([isWriting]) or organizing ([isOrganizing]) is confirmed first, on one
 * card; a step [isComposed] has its text written out before the card.
 */
enum class ActionKind(
    val written: String,
    val needs: Set<ActionField> = emptySet(),
    val isWriting: Boolean = false,
    val isOrganizing: Boolean = false,
    val isComposed: Boolean = false,
    val isMemory: Boolean = false,
    // A change to the note as a whole (its properties, tags, name, place or cards), to none of the entries in it.
    val isOnNote: Boolean = false
) {
    FIND_NOTES("find", setOf(ActionField.REQUEST)),
    SHOW_TASKS("tasks"),
    LIST_UNTAGGED("list_untagged"),
    LIST_BROKEN_LINKS("list_broken_links"),

    // Shown at once: nothing changes in the notes.
    OPEN_NOTE("open_note", setOf(ActionField.NOTE)),
    OPEN_TODAY("open_today"),
    SEARCH("show_search", setOf(ActionField.TEXT)),
    SHOW_PANEL("show_panel", setOf(ActionField.PANEL)),
    SPLIT_PANE("split_pane"),
    CLOSE_OTHER_TABS("close_other_tabs"),
    TOGGLE_SOURCE("toggle_source"),
    SET_THEME("set_theme", setOf(ActionField.THEME)),

    // Written into the notes, confirmed first.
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

    // A chart (a flowchart) written as its `.canvas` file from the steps and arrows the chat writes.
    CREATE_CHART(
        "make_chart",
        setOf(ActionField.TITLE, ActionField.TEXT),
        true,
        isComposed = true
    ),

    // Study cards made from a note and added to it; the open note when none is named.
    // Cards study the note whole: an entry the task left open is no question for them.
    MAKE_CARDS("make_cards", isWriting = true, isComposed = true, isOnNote = true),

    // A web page the request names, clipped into Web sources with notes about it (4.4).
    CLIP_URL(
        "clip",
        setOf(ActionField.URL),
        true,
        isComposed = true
    ),

    // A long text pasted with the request becomes a folder of linked notes, with an index note.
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

    // A line the person asks to take out ("take Deep Work off my reading list"): change_line with an empty text.
    REMOVE_LINE(
        "remove_line",
        setOf(ActionField.NOTE, ActionField.LINE),
        true
    ),

    // A note's own text written again as asked (formatted, tidied, made clearer), every fact kept.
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

    // Organizing, confirmed first with every note listed.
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

    // A line of the chat's memory written or taken out (docs/agent-memory.md).
    REMEMBER(
        "remember",
        setOf(ActionField.TEXT),
        true,
        isMemory = true
    ),
    FORGET("forget", setOf(ActionField.TEXT), true, isMemory = true);

    /** Whether a step of this kind changes the vault, so the plan waits for the card's Do it. */
    val isConfirmed: Boolean get() = isWriting || isOrganizing

    companion object {
        /** The steps that write one new note. */
        val ONE_NEW_NOTE = setOf(CREATE_NOTE, WRITE_FROM_NOTES)

        /** Those that write in today's note when they name none. */
        val INTO_TODAY = setOf(APPEND_TEXT, ADD_TASK)

        /** Those of [ONE_NEW_NOTE] and the notes made from a text. */
        val NEW_NOTES = ONE_NEW_NOTE + NOTES_FROM_TEXT

        /** Those of [ONE_NEW_NOTE] and a chart. */
        val ONE_NEW_FILE = ONE_NEW_NOTE + CREATE_CHART

        /** Those of [NEW_NOTES] and a chart. */
        val NEW_FILES = NEW_NOTES + CREATE_CHART
    }
}
