package app.notekea.feature.chat.domain.understand

enum class Writes {
    NOTHING,

    NEW_NOTE,

    IN_A_NOTE;

    val isInNote: Boolean get() = this != NOTHING
}
