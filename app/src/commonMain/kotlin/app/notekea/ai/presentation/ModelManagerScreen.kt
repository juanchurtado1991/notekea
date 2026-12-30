package app.notekea.ai.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.settings.SettingsSpotlight
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ModelManagerScreen(
    modifier: Modifier = Modifier,
    spotlight: SettingsSpotlight? = null,
    viewModel: ModelManagerViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()

    ModelManagerContent(
        state,
        viewModel::onIntent,
        modifier,
        spotlight
    )
}
