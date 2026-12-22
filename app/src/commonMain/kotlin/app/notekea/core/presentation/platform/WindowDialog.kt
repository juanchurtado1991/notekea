package app.notekea.core.presentation.platform

/**
 * The dialogs that open over the whole window, from the tool rail or macOS's app menu; [AI_MODEL] is Settings open at
 * its AI model section, from the chat; [PROPERTIES] at Properties, from "Add property".
 */
enum class WindowDialog {
    ABOUT,
    SETTINGS,
    AI_MODEL,
    SYNC,
    PROPERTIES
}
