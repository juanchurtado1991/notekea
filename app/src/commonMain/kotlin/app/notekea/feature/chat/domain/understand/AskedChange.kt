package app.notekea.feature.chat.domain.understand

enum class AskedChange(val written: String, val isWritten: Boolean = false) {
    NEW_NOTE("new_note"),
    ADD_TEXT("add_text", true),
    EDIT_TEXT("edit_text", true),
    ADD_TASK("add_task", true),

    REMINDER("reminder", true),
    FINISH_TASK("finish_task"),
    TAG("tag"),
    PROPERTY("property", true),
    LINK("link"),
    MOVE("move"),
    RENAME("rename"),
    DELETE("delete")
}
