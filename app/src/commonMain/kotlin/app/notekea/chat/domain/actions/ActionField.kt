package app.notekea.chat.domain.actions

/** A field of a planned step (3.9), as the model names it ([written]) in the plan's JSON. */
enum class ActionField(val written: String) {
    NOTE("note"),
    NOTES("notes"),
    FOLDER("folder"),
    TAG("tag"),
    TITLE("title"),
    TEXT("text"),
    LINE("line"),
    TEMPLATE("template"),
    PROPERTY("property"),
    VALUE("value"),
    TARGET("target"),
    DUE("due"),
    PERIOD("period"),
    PANEL("panel"),
    THEME("theme"),
    REQUEST("request"),
    URL("url")
}
