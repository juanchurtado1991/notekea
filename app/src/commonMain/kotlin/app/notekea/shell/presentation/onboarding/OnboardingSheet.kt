package app.notekea.shell.presentation.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaLogo
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.ui.llm.ChatBetaChip
import app.notekea.feature.vault.presentation.welcome.WelcomeBusyHint
import app.notekea.feature.vault.presentation.welcome.WelcomeErrorBanner
import app.notekea.feature.vault.presentation.welcome.WelcomeState
import app.notekea.resources.Res
import app.notekea.resources.chat_beta_explain
import app.notekea.resources.models_none_fit
import app.notekea.resources.models_slow
import app.notekea.resources.obsidian_not_shown
import app.notekea.resources.onboarding_ai_choice
import app.notekea.resources.onboarding_ai_download
import app.notekea.resources.onboarding_ai_none_title
import app.notekea.resources.onboarding_ai_text
import app.notekea.resources.onboarding_ai_title
import app.notekea.resources.onboarding_ask_text
import app.notekea.resources.onboarding_ask_title
import app.notekea.resources.onboarding_back
import app.notekea.resources.onboarding_continue
import app.notekea.resources.onboarding_create_vault
import app.notekea.resources.onboarding_not_now
import app.notekea.resources.onboarding_notes_text
import app.notekea.resources.onboarding_notes_title
import app.notekea.resources.onboarding_open_folder
import app.notekea.resources.onboarding_private_text
import app.notekea.resources.onboarding_private_title
import app.notekea.resources.onboarding_related_text
import app.notekea.resources.onboarding_related_title
import app.notekea.resources.onboarding_sample_vault
import app.notekea.resources.onboarding_skip
import app.notekea.resources.onboarding_start
import app.notekea.resources.onboarding_step
import app.notekea.resources.onboarding_welcome_title
import org.jetbrains.compose.resources.stringResource

private const val LOGO_DP = 56
private const val STEP_ICON_DP = 36
private const val FEATURE_ICON_DP = 24
private const val PREVIEW_MODEL = "Compact"
private const val PREVIEW_SIZE = "6.4 GB"

@Composable
internal fun OnboardingSheet(
    step: OnboardingStep,
    actions: OnboardingActions,
    welcome: WelcomeState,
    ai: OnboardingAi?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().padding(NotekeaDimensions.SpacingXl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingM)
    ) {
        AnimatedContent(step, Modifier.weight(1f)) { shown ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingM)
            ) {
                when (shown) {
                    OnboardingStep.WELCOME -> WelcomeStep()
                    OnboardingStep.NOTES -> NotesStep(actions, welcome)
                    OnboardingStep.AI -> AiStep(ai)
                }
            }
        }

        Buttons(
            step,
            actions,
            ai
        )

        Text(
            stringResource(
                Res.string.onboarding_step,
                step.ordinal + 1,
                OnboardingStep.entries.size
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ColumnScope.WelcomeStep() {
    NotekeaLogo(size = LOGO_DP.dp)
    Title(stringResource(Res.string.onboarding_welcome_title))

    Feature(
        NotekeaIcons.OnboardingPrivate,
        stringResource(Res.string.onboarding_private_title),
        stringResource(Res.string.onboarding_private_text)
    )

    Feature(
        NotekeaIcons.OnboardingRelated,
        stringResource(Res.string.onboarding_related_title),
        stringResource(Res.string.onboarding_related_text)
    )

    Feature(
        NotekeaIcons.OnboardingAsk,
        stringResource(Res.string.onboarding_ask_title),
        stringResource(Res.string.onboarding_ask_text)
    )
}

@Composable
private fun ColumnScope.NotesStep(actions: OnboardingActions, welcome: WelcomeState) {
    val isEnabled = !welcome.isBusy

    StepIcon(NotekeaIcons.Folder)
    Title(stringResource(Res.string.onboarding_notes_title))
    Subtitle(stringResource(Res.string.onboarding_notes_text))

    NotekeaSettingsGroup(
        listOf(
            {
                Choice(
                    NotekeaIcons.FolderOpen,
                    stringResource(Res.string.onboarding_open_folder),
                    actions.onOpenFolder,
                    isEnabled
                )
            },
            {
                Choice(
                    NotekeaIcons.NewVault,
                    stringResource(Res.string.onboarding_create_vault),
                    actions.onCreateVault,
                    isEnabled
                )
            },
            {
                Choice(
                    NotekeaIcons.SampleVault,
                    stringResource(Res.string.onboarding_sample_vault),
                    actions.onSampleVault,
                    isEnabled
                )
            }
        ),
        Modifier.fillMaxWidth()
    )

    when {
        welcome.error != null || welcome.hasUnexpectedError -> {
            WelcomeErrorBanner(
                welcome.platformConventions,
                actions.onErrorDismiss,
                actions.onLocate,
                welcome.error.takeUnless { welcome.hasUnexpectedError }
            )
        }

        welcome.isBusy -> {
            WelcomeBusyHint()
        }

        else -> {
            NotekeaMutedText(stringResource(Res.string.obsidian_not_shown))
        }
    }
}

@Composable
private fun ColumnScope.AiStep(ai: OnboardingAi?) {
    StepIcon(NotekeaIcons.ChatAnswer)

    if (ai is OnboardingAi.NotEnoughMemory) {
        Title(stringResource(Res.string.onboarding_ai_none_title))
        Subtitle(stringResource(Res.string.models_none_fit, ai.neededGb, ai.memoryGb))
        return
    }

    Title(stringResource(Res.string.onboarding_ai_title))
    ChatBetaChip()
    Subtitle(stringResource(Res.string.onboarding_ai_text))
    Subtitle(stringResource(Res.string.chat_beta_explain))

    if (ai is OnboardingAi.Offer) {
        NotekeaSettingsGroup(
            listOf({
                NotekeaSettingsRow(
                    stringResource(Res.string.onboarding_ai_choice, ai.name, ai.size),
                    detail = if (ai.isSlow) stringResource(Res.string.models_slow) else null
                )
            }),
            Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Buttons(step: OnboardingStep, actions: OnboardingActions, ai: OnboardingAi?) {
    Row(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        if (step != OnboardingStep.WELCOME) {
            TextButton(stringResource(Res.string.onboarding_back), actions.onBack)
        }

        Spacer(Modifier.weight(1f))

        when (step) {
            OnboardingStep.WELCOME -> {
                TextButton(stringResource(Res.string.onboarding_skip), actions.onFinish)

                NotekeaButton(stringResource(Res.string.onboarding_continue), actions.onContinue)
            }

            OnboardingStep.NOTES -> {
                TextButton(stringResource(Res.string.onboarding_skip), actions.onFinish)
            }

            OnboardingStep.AI -> {
                AiButtons(actions, ai)
            }
        }
    }
}

@Composable
private fun AiButtons(actions: OnboardingActions, ai: OnboardingAi?) {
    if (ai is OnboardingAi.NotEnoughMemory) {
        NotekeaButton(stringResource(Res.string.onboarding_start), actions.onFinish)
        return
    }

    TextButton(stringResource(Res.string.onboarding_not_now), actions.onFinish)

    if (ai is OnboardingAi.Offer) {
        NotekeaButton(stringResource(Res.string.onboarding_ai_download), actions.onDownload)
    }
}

@Composable
private fun TextButton(text: String, onClick: () -> Unit) {
    NotekeaButton(text, onClick, style = NotekeaButtonStyle.TEXT)
}

@Composable
private fun Title(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun Subtitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun StepIcon(icon: ImageVector) {
    Icon(
        icon,
        null,
        Modifier.size(STEP_ICON_DP.dp),
        MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun Feature(icon: ImageVector, title: String, text: String) {
    Row(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingM),
        Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            Modifier.size(FEATURE_ICON_DP.dp),
            MaterialTheme.colorScheme.primary
        )

        Column {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            NotekeaMutedText(text)
        }
    }
}

@Composable
private fun Choice(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    isEnabled: Boolean
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(isEnabled, role = Role.Button, onClick = onClick)
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .padding(NotekeaDimensions.SpacingM, NotekeaDimensions.SpacingS),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            MaterialTheme.colorScheme.primary
        )

        Text(
            label,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Icon(
            NotekeaIcons.Expand,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun OnboardingSheetPreview() {
    NotekeaPreviewThemes {
        OnboardingSheet(
            OnboardingStep.WELCOME,
            OnboardingActions(),
            WelcomeState(PreviewPlatformConventions.linux),
            OnboardingAi.Offer(PREVIEW_MODEL, PREVIEW_SIZE)
        )
    }
}
