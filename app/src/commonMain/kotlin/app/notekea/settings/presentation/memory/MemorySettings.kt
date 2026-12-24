package app.notekea.settings.presentation.memory

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.folderMenuOf
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsChoiceRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsSwitchRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.KeepBeforeWindowClose
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.properties_empty
import app.notekea.resources.settings_folder_root
import app.notekea.resources.settings_memory_about
import app.notekea.resources.settings_memory_cancel
import app.notekea.resources.settings_memory_country
import app.notekea.resources.settings_memory_currency
import app.notekea.resources.settings_memory_empty
import app.notekea.resources.settings_memory_failed
import app.notekea.resources.settings_memory_forget
import app.notekea.resources.settings_memory_forget_all
import app.notekea.resources.settings_memory_forget_all_message
import app.notekea.resources.settings_memory_forget_all_title
import app.notekea.resources.settings_memory_language
import app.notekea.resources.settings_memory_learnt
import app.notekea.resources.settings_memory_left_out
import app.notekea.resources.settings_memory_new_notes
import app.notekea.resources.settings_memory_no_vault
import app.notekea.resources.settings_memory_on
import app.notekea.resources.settings_memory_on_detail
import app.notekea.resources.settings_memory_pages
import app.notekea.resources.settings_memory_pages_detail
import app.notekea.resources.settings_memory_where
import app.notekea.resources.settings_section_memory
import kotlinx.coroutines.CompletableDeferred
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val FIELD_WIDTH_DP = 200

/**
 * Settings → Chat memory: the switch, "About you" with its simple fields, and what the chat learnt, a row a line with
 * Forget on hover and right-click; Forget everything… at the bottom, confirmed first.
 */
@Composable
internal fun MemorySettings(
    state: MemorySettingsState,
    onIntent: (MemorySettingsIntent) -> Unit,
    spotlight: SettingsSpotlight?,
    modifier: Modifier = Modifier
) {
    // Read again each time the page shows: the chat may have remembered something since.
    LaunchedEffect(Unit) { onIntent(MemorySettingsIntent.OnShown) }

    // Registered before the fields', so it runs after them: what they commit is written.
    KeepBeforeWindowClose {
        val done = CompletableDeferred<Unit>()
        onIntent(MemorySettingsIntent.OnFlushRequest(done))
        done.await()
        true
    }

    NotekeaSettingsPage(
        stringResource(Res.string.settings_section_memory),
        modifier
    ) {
        Switch(state, onIntent, spotlight)

        if (!state.hasVault) {
            NotekeaMutedText(
                stringResource(Res.string.settings_memory_no_vault),
                style = MaterialTheme.typography.bodyMedium
            )

            return@NotekeaSettingsPage
        }

        val failed = stringResource(Res.string.settings_memory_failed)

        if (state.hasFailed) {
            NotekeaMutedText(failed, style = MaterialTheme.typography.bodyMedium)
        }

        About(state, onIntent)
        Learnt(state, onIntent)

        val forgetAllAt = spotlight?.serialFor(SettingsPlace.CHAT_MEMORY_FORGET_ALL)

        NotekeaSpotlight(forgetAllAt) {
            NotekeaButton(
                stringResource(Res.string.settings_memory_forget_all),
                { onIntent(MemorySettingsIntent.OnForgetAll) },
                style = NotekeaButtonStyle.SECONDARY
            )
        }
    }

    if (state.isForgetting) {
        NotekeaConfirmDialog(
            stringResource(Res.string.settings_memory_forget_all_title),
            stringResource(Res.string.settings_memory_forget_all_message),
            stringResource(Res.string.settings_memory_forget),
            stringResource(Res.string.settings_memory_cancel),
            { onIntent(MemorySettingsIntent.OnForgetAllConfirm) },
            { onIntent(MemorySettingsIntent.OnForgetAllCancel) },
            isDestructive = true
        )
    }
}

@Composable
private fun Switch(
    state: MemorySettingsState,
    onIntent: (MemorySettingsIntent) -> Unit,
    spotlight: SettingsSpotlight?
) {
    val label = stringResource(Res.string.settings_memory_on)

    NotekeaSpotlight(spotlight?.serialFor(SettingsPlace.CHAT_MEMORY_ON)) {
        NotekeaSettingsGroup(
            listOf(
                {
                    NotekeaSettingsSwitchRow(
                        label,
                        state.isOn,
                        { onIntent(MemorySettingsIntent.OnToggle) },
                        detail = stringResource(Res.string.settings_memory_on_detail)
                    )
                },
                {
                    NotekeaSettingsSwitchRow(
                        stringResource(Res.string.settings_memory_pages),
                        state.asksBeforePages,
                        { onIntent(MemorySettingsIntent.OnPagesAskToggle) },
                        detail = stringResource(Res.string.settings_memory_pages_detail)
                    )
                }
            )
        )
    }
}

// The simple fields, each a line of the memory the chat reads at every turn.
@Composable
private fun About(state: MemorySettingsState, onIntent: (MemorySettingsIntent) -> Unit) {
    val commit = { field: MemoryField, value: String ->
        onIntent(
            MemorySettingsIntent.OnFieldCommit(field, value)
        )
    }

    NotekeaSettingsGroup(
        header = stringResource(Res.string.settings_memory_about),
        rows = listOf(
            { FieldRow(Res.string.settings_memory_country, MemoryField.COUNTRY, state, commit) },
            { FieldRow(Res.string.settings_memory_currency, MemoryField.CURRENCY, state, commit) },
            { FieldRow(Res.string.settings_memory_language, MemoryField.LANGUAGE, state, commit) },
            {
                NewNotesRow(
                    state,
                    { commit(MemoryField.NEW_NOTES, it) }
                )
            }
        )
    )
}

@Composable
private fun FieldRow(
    label: StringResource,
    field: MemoryField,
    state: MemorySettingsState,
    onCommit: (MemoryField, String) -> Unit
) {
    NotekeaSettingsRow(stringResource(label)) {
        NotekeaPropertyField(
            state.valueOf(field),
            { onCommit(field, it) },
            Modifier.width(FIELD_WIDTH_DP.dp),
            stringResource(Res.string.properties_empty)
        )
    }
}

@Composable
private fun NewNotesRow(state: MemorySettingsState, onChoose: (String) -> Unit) {
    val label = stringResource(Res.string.settings_memory_new_notes)
    val root = stringResource(Res.string.settings_folder_root)
    val current = state.valueOf(MemoryField.NEW_NOTES)

    val choices = folderMenuOf(
        folder = current,
        folders = state.folders,
        root = root,
        onChoose = onChoose
    )

    NotekeaSettingsChoiceRow(
        label,
        current.ifEmpty { root },
        choices
    )
}

// What the chat learnt, a row a line with where it came from; empty, what it can learn.
@Composable
private fun Learnt(state: MemorySettingsState, onIntent: (MemorySettingsIntent) -> Unit) {
    val header = stringResource(Res.string.settings_memory_learnt)
    val footnote = stringResource(Res.string.settings_memory_where)

    if (state.lines.isEmpty()) {
        NotekeaSettingsGroup(
            header = header,
            footnote = footnote,
            rows = listOf {
                val empty = stringResource(Res.string.settings_memory_empty)
                NotekeaSettingsRow(empty)
            }
        )

        return
    }

    NotekeaSettingsGroup(
        header = header,
        footnote = footnote,
        rows = state.lines.map { line ->
            {
                LearntRow(
                    line,
                    line in state.leftOut,
                    { onIntent(MemorySettingsIntent.OnForget(line.text)) }
                )
            }
        }
    )
}

@Composable
private fun LearntRow(line: MemoryLine, isLeftOut: Boolean, onForget: () -> Unit) {
    val forget = stringResource(Res.string.settings_memory_forget)
    val detail = if (isLeftOut) stringResource(Res.string.settings_memory_left_out) else line.origin
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()

    NotekeaContextMenuArea(
        listOf(
            listOf(
                NotekeaMenuItem(forget, onForget, NotekeaIcons.Delete)
            )
        )
    ) {
        Row(
            Modifier.fillMaxWidth().hoverable(interaction),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            NotekeaSettingsRow(
                line.text,
                detail = detail,
                modifier = Modifier.weight(1f)
            )

            if (isHovered) {
                NotekeaIconButton(NotekeaIcons.Delete, forget, onForget)
            }
        }
    }
}

@Preview
@Composable
private fun MemorySettingsPreview() {
    NotekeaPreviewThemes {
        MemorySettings(
            MemorySettingsState(
                true,
                fields = mapOf(MemoryField.COUNTRY to "Colombia", MemoryField.CURRENCY to "COP"),
                lines = listOf(
                    MemoryLine(MemorySection.PEOPLE, "\"Laura\" is [[Laura Castro]]", "2026-11-15, chat: you chose"),
                    MemoryLine(MemorySection.SOURCES, "Trusted: fao.org", "2026-11-15, chat: you said")
                )
            ),
            {},
            null
        )
    }
}
