package app.notekea.feature.chat.domain.actions

enum class ActionField(val written: String) {
    NOTE("note"),
    NOTES("notes"),
    FOLDER("folder"),
    TAG("tag"),
    TITLE("title"),
    TEXT("text"),
    LINE("line"),

    SECTION("section"),
    TEMPLATE("template"),
    PROPERTY("property"),
    VALUE("value"),
    TARGET("target"),
    DUE("due"),
    PANEL("panel"),
    THEME("theme"),
    REQUEST("request"),
    URL("url")
}
