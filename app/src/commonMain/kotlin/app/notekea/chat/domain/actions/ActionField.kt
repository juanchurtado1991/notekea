package app.notekea.chat.domain.actions

/** A field of a planned step, as the model names it ([written]) in the plan's JSON. */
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
    PANEL("panel"),
    THEME("theme"),
    REQUEST("request"),
    URL("url"),

    // Whether a note written again is translated: true or false.
    TRANSLATED("translated")
}
