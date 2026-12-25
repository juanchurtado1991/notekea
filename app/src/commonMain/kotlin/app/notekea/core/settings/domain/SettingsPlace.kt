package app.notekea.core.settings.domain

/**
 * Every setting a user can be shown: its section ([topic]) and what it does ([about]), as the chat model reads it to
 * tell which one a question is about, whatever language it is asked in.
 */
enum class SettingsPlace(
    val topic: SettingsTopic,
    val about: String
) {
    CHAT_MEMORY_ON(SettingsTopic.CHAT_MEMORY, "whether the chat remembers things between conversations"),
    CHAT_MEMORY_FORGET_ALL(SettingsTopic.CHAT_MEMORY, "erase everything the chat remembers"),
    GENERAL_LANGUAGE(SettingsTopic.GENERAL, "the language of the app's menus and buttons"),
    GENERAL_OPEN_LAST_VAULT(SettingsTopic.GENERAL, "open the last vault when the app starts"),
    GENERAL_SHOW_WELCOME(SettingsTopic.GENERAL, "show the first-run welcome again"),
    EDITOR_TEXT_SIZE(SettingsTopic.EDITOR, "how big a note's text is"),
    EDITOR_LINE_WIDTH(SettingsTopic.EDITOR, "how wide a note's lines are"),
    PROPERTIES_NEW_NOTE(
        SettingsTopic.PROPERTIES,
        "the properties every new note gets, such as its creation date, due date or tags"
    ),
    PROPERTIES_STATUSES(SettingsTopic.PROPERTIES, "the statuses a note can have, and adding or removing one"),
    PROPERTIES_CUSTOM(SettingsTopic.PROPERTIES, "properties of the person's own, and making a new one"),
    FILES_ATTACHMENTS(SettingsTopic.FILES, "the folder for attachments, such as pictures"),
    FILES_DAILY_FOLDER(SettingsTopic.FILES, "the folder for daily notes, the journal"),
    FILES_DAILY_FORMAT(SettingsTopic.FILES, "how the date is written in a daily note's name"),
    FILES_TEMPLATES(SettingsTopic.FILES, "the folder for templates"),
    SHORTCUTS_LIST(SettingsTopic.SHORTCUTS, "the list of keyboard shortcuts"),
    ABOUT_VERSION(SettingsTopic.ABOUT, "which version of the app this is"),
    ABOUT_DIAGNOSTICS(SettingsTopic.ABOUT, "copy the diagnostics and logs for reporting a bug"),
    ABOUT_PRIVACY(SettingsTopic.ABOUT, "what happens to the person's data, telemetry and the licenses"),
    APPEARANCE_MODE(SettingsTopic.APPEARANCE, "dark, light or the system's mode"),
    APPEARANCE_REDUCE_MOTION(SettingsTopic.APPEARANCE, "fewer animations"),
    APPEARANCE_SYSTEM_ACCENT(SettingsTopic.APPEARANCE, "use the system's accent color"),
    APPEARANCE_THEME(SettingsTopic.APPEARANCE, "the color theme"),
    AI_MODEL_SIZE(SettingsTopic.AI_MODEL, "download the recommended AI model"),
    AI_MODEL_OTHER_SIZES(SettingsTopic.AI_MODEL, "the other sizes of the AI model, smaller or more powerful"),
    AI_MODEL_FOLDER(SettingsTopic.AI_MODEL, "the folder where the AI models are kept"),
    SYNC_ADDRESS(SettingsTopic.SYNC, "the address of the repository to sync with"),
    SYNC_TOKEN(SettingsTopic.SYNC, "the access token, used as the password to sync"),
    SYNC_AUTO(SettingsTopic.SYNC, "sync by itself, without being asked"),
    SYNC_INTERVAL(SettingsTopic.SYNC, "how often to look for changes, in minutes"),
    SYNC_CONNECT(SettingsTopic.SYNC, "connect to the repository, sync now or stop syncing")
}
