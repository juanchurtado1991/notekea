package app.notekea.chat.domain.understand

/** A thing a request asks done to the notes; [isWritten] when it puts something in a note there is. */
enum class AskedChange(
    val written: String,
    val isWritten: Boolean = false
) {
    NEW_NOTE("new_note"),
    ADD_TEXT("add_text", true),
    EDIT_TEXT("edit_text", true),
    ADD_TASK("add_task", true),

    /** To be told of something at a time, which the app cannot do: a task is what it can add. */
    REMINDER("reminder", true),
    FINISH_TASK("finish_task"),
    TAG("tag"),
    PROPERTY("property", true),
    LINK("link"),
    MOVE("move"),
    RENAME("rename"),
    DELETE("delete")
}
