package app.notekea.core.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.notekea.core.platform.domain.SettingsDamage
import app.notekea.core.platform.domain.SettingsHealth
import app.notekea.core.ui.window.WindowBanner
import app.notekea.resources.Res
import app.notekea.resources.settings_damaged_lost
import app.notekea.resources.settings_damaged_restored
import app.notekea.resources.settings_missing_restored
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Says once, at the start, what was done with a settings file that could not be read. */
@Composable
fun DamagedSettingsNotice(health: SettingsHealth = koinInject()) {
    var shown by remember { mutableStateOf(health.damage) }

    val message = when (shown) {
        SettingsDamage.RESTORED -> Res.string.settings_damaged_restored
        SettingsDamage.MISSING_RESTORED -> Res.string.settings_missing_restored
        SettingsDamage.LOST -> Res.string.settings_damaged_lost
        null -> return
    }

    WindowBanner(stringResource(message)) { shown = null }
}
