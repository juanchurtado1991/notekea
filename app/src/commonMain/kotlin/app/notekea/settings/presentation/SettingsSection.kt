package app.notekea.settings.presentation

import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.settings.domain.SettingsTopic
import app.notekea.resources.Res
import app.notekea.resources.settings_section_about
import app.notekea.resources.settings_section_ai
import app.notekea.resources.settings_section_appearance
import app.notekea.resources.settings_section_editor
import app.notekea.resources.settings_section_files
import app.notekea.resources.settings_section_general
import app.notekea.resources.settings_section_memory
import app.notekea.resources.settings_section_properties
import app.notekea.resources.settings_section_shortcuts
import app.notekea.resources.settings_section_suggestions
import app.notekea.resources.settings_section_sync
import org.jetbrains.compose.resources.StringResource

/** The sections of Settings, in the order of its sidebar, by their [label] and [icon]; asked about as [topic]. */
enum class SettingsSection(
    val label: StringResource,
    val icon: ImageVector,
    val topic: SettingsTopic
) {
    GENERAL(
        Res.string.settings_section_general,
        NotekeaIcons.Settings,
        SettingsTopic.GENERAL
    ),
    APPEARANCE(
        Res.string.settings_section_appearance,
        NotekeaIcons.SettingsAppearance,
        SettingsTopic.APPEARANCE
    ),
    EDITOR(
        Res.string.settings_section_editor,
        NotekeaIcons.SettingsEditor,
        SettingsTopic.EDITOR
    ),
    PROPERTIES(
        Res.string.settings_section_properties,
        NotekeaIcons.Properties,
        SettingsTopic.PROPERTIES
    ),
    FILES(
        Res.string.settings_section_files,
        NotekeaIcons.Files,
        SettingsTopic.FILES
    ),
    AI_MODEL(
        Res.string.settings_section_ai,
        NotekeaIcons.ChatAnswer,
        SettingsTopic.AI_MODEL
    ),
    CHAT_MEMORY(
        Res.string.settings_section_memory,
        NotekeaIcons.Bookmark,
        SettingsTopic.CHAT_MEMORY
    ),
    SUGGESTIONS(
        Res.string.settings_section_suggestions,
        NotekeaIcons.Suggestions,
        SettingsTopic.SUGGESTIONS
    ),
    SYNC(
        Res.string.settings_section_sync,
        NotekeaIcons.Syncing,
        SettingsTopic.SYNC
    ),
    SHORTCUTS(
        Res.string.settings_section_shortcuts,
        NotekeaIcons.SettingsShortcuts,
        SettingsTopic.SHORTCUTS
    ),
    ABOUT(
        Res.string.settings_section_about,
        NotekeaIcons.About,
        SettingsTopic.ABOUT
    );

    companion object {
        /** The section a question about [topic] opens. */
        fun of(topic: SettingsTopic): SettingsSection = entries.first { it.topic == topic }
    }
}
