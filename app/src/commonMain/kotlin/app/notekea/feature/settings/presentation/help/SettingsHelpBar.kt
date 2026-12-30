package app.notekea.feature.settings.presentation.help

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.fields.NotekeaPromptField
import app.notekea.core.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.core.ui.llm.ModelNotice
import app.notekea.feature.settings.domain.SettingsHelpError
import app.notekea.feature.settings.domain.SettingsHelpExchange
import app.notekea.resources.Res
import app.notekea.resources.chat_send
import app.notekea.resources.chat_stop
import app.notekea.resources.model_memory_message
import app.notekea.resources.model_too_large_message
import app.notekea.resources.settings_help_failed
import app.notekea.resources.settings_help_hint
import app.notekea.resources.settings_help_intro
import app.notekea.resources.settings_help_no_model
import app.notekea.resources.settings_help_show
import app.notekea.resources.settings_help_sync_steps
import app.notekea.resources.settings_help_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsHelpBar(
    state: SettingsHelpState,
    isSync: Boolean,
    onDraftChange: (String) -> Unit,
    onAsk: () -> Unit,
    onStop: () -> Unit,
    onShow: (SettingsPlace) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.padding(NotekeaDimensions.SpacingL), Arrangement.spacedBy(NotekeaDimensions.SpacingM)) {
        Text(
            stringResource(Res.string.settings_help_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (state.model.canAsk) {
            Conversation(
                state,
                isSync,
                onShow,
                Modifier.weight(1f)
            )

            NotekeaPromptField(
                state.draft,
                onDraftChange,
                stringResource(Res.string.settings_help_hint),
                stringResource(Res.string.chat_send),
                stringResource(Res.string.chat_stop),
                state.isAnswering,
                state.canAsk,
                onAsk,
                onStop,
                Modifier.fillMaxWidth(),
                true
            )
        } else {
            if (isSync) Reply(stringResource(Res.string.settings_help_sync_steps))

            ModelNotice(
                state.model,
                { onShow(SettingsPlace.AI_MODEL_SIZE) },
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun Conversation(
    state: SettingsHelpState,
    isSync: Boolean,
    onShow: (SettingsPlace) -> Unit,
    modifier: Modifier
) {
    val intro = if (isSync) Res.string.settings_help_sync_steps else Res.string.settings_help_intro

    val scrollState = rememberScrollState()

    LaunchedEffect(state.exchanges, state.error) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    NotekeaScrollArea(scrollState, modifier) {
        Column(Modifier.fillMaxWidth().verticalScroll(scrollState), Arrangement.spacedBy(NotekeaDimensions.SpacingM)) {
            Reply(stringResource(intro))
            state.exchanges.forEach { exchange -> Exchange(exchange, onShow) }
            state.error?.let { Problem(it) }
        }
    }
}

@Composable
private fun Exchange(exchange: SettingsHelpExchange, onShow: (SettingsPlace) -> Unit) {
    Box(Modifier.fillMaxWidth(), Alignment.CenterEnd) {
        NotekeaMutedText(
            exchange.question,
            Modifier
                .clip(shape = MaterialTheme.shapes.medium)
                .background(color = MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(NotekeaDimensions.SpacingM),
            style = MaterialTheme.typography.bodyMedium
        )
    }

    if (exchange.reply.isNotEmpty()) Reply(exchange.reply)

    exchange.place?.let { place ->
        NotekeaButton(
            stringResource(resource = Res.string.settings_help_show, stringResource(nameOf(place))),
            { onShow(place) },
            style = NotekeaButtonStyle.SECONDARY
        )
    }
}

@Composable
private fun Reply(text: String) {
    Text(
        text,
        Modifier
            .fillMaxWidth()
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.medium
            ).padding(NotekeaDimensions.SpacingM),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun Problem(error: SettingsHelpError) {
    val message = when (error) {
        SettingsHelpError.NoModel -> Res.string.settings_help_no_model
        SettingsHelpError.NotEnoughMemory -> Res.string.model_memory_message
        SettingsHelpError.ModelTooLarge -> Res.string.model_too_large_message
        SettingsHelpError.ModelFailed -> Res.string.settings_help_failed
    }

    NotekeaMutedText(stringResource(message), style = MaterialTheme.typography.bodyMedium)
}
