package app.notekea.shell.presentation.onboarding

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaDialog
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.ui.text.formatBytes
import app.notekea.feature.ai.presentation.manager.ModelManagerIntent
import app.notekea.feature.ai.presentation.manager.ModelManagerViewModel
import app.notekea.feature.vault.presentation.welcome.NewVaultForm
import app.notekea.feature.vault.presentation.welcome.WelcomeIntent
import app.notekea.feature.vault.presentation.welcome.WelcomeViewModel
import app.notekea.resources.Res
import app.notekea.resources.welcome_new_vault_default_name
import app.notekea.shell.presentation.follow.LocalWindowLoading
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val SHEET_WIDTH_DP = 460
private const val SHEET_HEIGHT_DP = 440

@Composable
fun OnboardingHost(viewModel: OnboardingViewModel = koinViewModel(), welcome: WelcomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    val welcomeState by welcome.state.collectAsState()

    val isOpen = OnboardingGate.isOpen(
        state.isShown,
        welcomeState.isLoading,
        welcomeState.openedVault?.path,
        LocalWindowLoading.current.loadedVault
    )

    if (isOpen) {
        OnboardingSteps(state, viewModel::onIntent, welcome)
    }
}

@Composable
private fun OnboardingSteps(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    welcome: WelcomeViewModel = koinViewModel(),
    models: ModelManagerViewModel = koinViewModel()
) {
    val welcomeState by welcome.state.collectAsState()
    val modelState by models.state.collectAsState()
    val suggestedName = stringResource(Res.string.welcome_new_vault_default_name)
    val openedVault = welcomeState.openedVault

    var passed by remember(openedVault) { mutableStateOf(false) }

    LaunchedEffect(openedVault, state.step) {
        if (openedVault != null &&
            !passed &&
            state.step == OnboardingStep.NOTES
        ) {
            passed = true
            onIntent(OnboardingIntent.OnVaultOpened)
        }
    }

    val hasForm = welcomeState.panel is NewVaultForm

    LaunchedEffect(hasForm) {
        if (!hasForm && openedVault == null) onIntent(OnboardingIntent.OnWaitEnd)
    }

    if (state.isWaiting) return

    val recommended = modelState.models.firstOrNull { it.size == modelState.recommended }

    val hasModel = modelState.active != null

    val aiChoice = recommended?.takeIf { !hasModel }?.let {
        OnboardingAiChoice(it.name, formatBytes(it.downloadBytes))
    }

    val actions = OnboardingActions(
        { onIntent(OnboardingIntent.OnContinue) },
        { onIntent(OnboardingIntent.OnBack) },
        { onIntent(OnboardingIntent.OnFinish) },
        { welcome.onIntent(WelcomeIntent.OnOpenFolderClick) },
        {
            createVault(welcome, suggestedName, onIntent)
        },
        { welcome.onIntent(WelcomeIntent.OnSampleVaultClick) },
        { download(models, recommended?.size, onIntent) }
    )

    NotekeaDialog(
        { onIntent(OnboardingIntent.OnFinish) },
        Modifier.size(SHEET_WIDTH_DP.dp, SHEET_HEIGHT_DP.dp)
    ) { OnboardingSheet(state.step, actions, aiChoice) }
}

private fun createVault(
    welcome: WelcomeViewModel,
    name: String,
    onIntent: (OnboardingIntent) -> Unit
) {
    onIntent(OnboardingIntent.OnWait)
    welcome.onIntent(WelcomeIntent.OnCreateVaultClick(name))
}

private fun download(
    models: ModelManagerViewModel,
    size: ModelSize?,
    onIntent: (OnboardingIntent) -> Unit
) {
    size?.let { models.onIntent(ModelManagerIntent.OnInstall(it)) }
    onIntent(OnboardingIntent.OnFinish)
}
