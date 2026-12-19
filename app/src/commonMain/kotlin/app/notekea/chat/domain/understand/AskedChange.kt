package app.notekea.chat.domain.understand

/** A thing a request asks done to the notes; [isWritten] when it puts something in a note there is. */
enum class AskedChange(
    val written: String,
    val isWritten: Boolean = false
) {
    NEW_NOTE(written = "new_note"),
    ADD_TEXT(written = "add_text", isWritten = true),
    EDIT_TEXT(written = "edit_text", isWritten = true),
    ADD_TASK(written = "add_task", isWritten = true),
    FINISH_TASK(written = "finish_task"),
    TAG(written = "tag"),
    PROPERTY(written = "property", isWritten = true),
    LINK(written = "link"),
    MOVE(written = "move"),
    RENAME(written = "rename"),
    DELETE(written = "delete")
}
