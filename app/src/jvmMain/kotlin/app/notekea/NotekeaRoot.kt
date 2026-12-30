package app.notekea

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.designsystem.components.FocusVisibility
import app.notekea.core.designsystem.components.LocalFocusVisibility
import app.notekea.core.designsystem.components.followsFocusInput
import app.notekea.core.designsystem.gestures.LocalResizePointerIcon
import app.notekea.core.designsystem.platform.LocalPlatformConventions
import app.notekea.core.designsystem.platform.LocalWindowCloseGuard
import app.notekea.core.designsystem.theme.LocalAppearance
import app.notekea.core.designsystem.theme.LocalSystemAccent
import app.notekea.core.designsystem.theme.LocalSystemDarkTheme
import app.notekea.core.designsystem.theme.LocalSystemReduceMotion
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.ui.environment.AppEnvironment
import app.notekea.core.ui.environment.LocalAppPreferences
import app.notekea.core.ui.environment.LocalAppVersion
import app.notekea.core.ui.files.LocalFileDrop
import app.notekea.core.ui.files.awtFileDrop
import app.notekea.core.ui.language.AppLocale
import app.notekea.core.ui.links.LinkOpening
import app.notekea.core.ui.settings.DamagedSettingsNotice
import app.notekea.core.ui.shortcuts.LocalShortcutDispatcher
import app.notekea.core.ui.video.DesktopVideoPlayer
import app.notekea.core.ui.video.LocalVideoPlayer
import app.notekea.core.ui.window.LocalWindowDialogs
import app.notekea.core.ui.window.WindowCloseQuestion
import app.notekea.core.ui.window.WindowCloseShortcuts
import app.notekea.core.ui.window.WindowHost
import app.notekea.core.ui.window.WindowsTitleBarTheme
import app.notekea.core.ui.zoom.UiZoom
import app.notekea.core.web.presentation.LocalWebBrowser
import app.notekea.core.web.presentation.WebBrowserControls
import app.notekea.core.web.presentation.WebBrowserViewModel
import app.notekea.feature.ai.presentation.manager.ModelManagerScreen
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.sync.presentation.SyncSettingsScreen
import app.notekea.feature.tree.presentation.view.VaultScope
import app.notekea.feature.vault.presentation.welcome.WelcomeScreen
import app.notekea.shell.presentation.VaultWindow
import app.notekea.shell.presentation.onboarding.OnboardingHost
import app.notekea.shell.presentation.workspace.WindowDialogsHost
import java.awt.Cursor
import org.koin.compose.viewmodel.koinViewModel

// Static, so a new language recomposes every scope: Compose resources read the locale only when they recompose.
private val LocalLanguage = staticCompositionLocalOf { AppLanguage.SYSTEM }

@Composable
fun NotekeaAppLocals(
    environment: AppEnvironment,
    initialAppearance: Appearance,
    initialPreferences: AppPreferences,
    content: @Composable () -> Unit
) {
    val darkTheme = remember(environment) { environment.systemAppearance.observeDarkTheme() }

    val appearances = remember(environment) { environment.appearanceStore.observe() }
    val preferenceChanges = remember(environment) { environment.preferencesStore.observe() }
    val preferences by preferenceChanges.collectAsState(initialPreferences)

    val isSystemDark by darkTheme.collectAsState(null)
    val appearance by appearances.collectAsState(initialAppearance)

    val isMotionReduced by produceState(false, environment) {
        value = environment.systemMotion.isReduced()
    }

    val systemAccent by produceState<Color?>(null, environment) {
        value = environment.systemAccent.read()?.let { Color(it) }
    }

    // Read before anything shows, as reading each reply language changes the default locale for a moment.
    remember { ReplyLanguage.entries.forEach { AppLocale.resourcesOf(it.tag) } }
    remember(preferences.language) { AppLocale.apply(preferences.language) }

    CompositionLocalProvider(
        LocalAppPreferences provides preferences,
        LocalLanguage provides preferences.language,
        LocalSystemAccent provides systemAccent
    ) {
        AppLocals(
            isMotionReduced,
            appearance,
            environment.systemEnvironment.appVersion,
            content,
            isSystemDark
        )
    }
}

@Composable
private fun AppLocals(
    isMotionReduced: Boolean,
    appearance: Appearance,
    appVersion: String,
    content: @Composable () -> Unit,
    isSystemDark: Boolean?
) {
    CompositionLocalProvider(
        LocalSystemDarkTheme provides isSystemDark,
        LocalSystemReduceMotion provides isMotionReduced,
        LocalAppearance provides appearance,
        LocalFileDrop provides ::awtFileDrop,
        LocalVideoPlayer provides { location, onCannotPlay, modifier ->
            DesktopVideoPlayer(
                location,
                onCannotPlay,
                modifier
            )
        },
        LocalAppVersion provides appVersion,
        LocalResizePointerIcon provides PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR)),
        content = content
    )
}

@Composable
fun NotekeaRoot(host: WindowHost, onClose: () -> Unit) {
    val focusVisibility = remember { FocusVisibility() }

    CompositionLocalProvider(
        LocalPlatformConventions provides host.conventions,
        LocalShortcutDispatcher provides host.shortcuts,
        LocalWindowCloseGuard provides host.closeGuard,
        LocalWindowDialogs provides host.dialogs,
        LocalFocusVisibility provides focusVisibility
    ) {
        WindowCloseShortcuts(host.conventions, onClose)

        Box(Modifier.fillMaxSize().followsFocusInput(focusVisibility)) {
            UiZoom(host.conventions) {
                WindowContent(host)
            }
        }
    }
}

@Composable
private fun WindowContent(host: WindowHost) {
    var openVault by remember { mutableStateOf<String?>(null) }

    App {
        WithWebBrowser {
            LinkOpening {
                WindowsTitleBarTheme()

                WelcomeScreen(
                    { host.vaultName = it },
                    { vault, vaultGuard, onSwitchVault ->
                        DisposableEffect(vault.path) {
                            openVault = vault.path

                            onDispose {
                                if (openVault == vault.path) openVault = null
                            }
                        }

                        VaultScope(vault.path, vaultGuard) {
                            VaultWindow(
                                vault.path,
                                vault.name,
                                onSwitchVault,
                                onActiveTabChange = { host.activeTabName = it }
                            )
                        }
                    }
                )

                WindowDialogsHost(
                    host.conventions,
                    host.dialogs,
                    vaultPath = openVault,
                    aiModelSection = { modifier, spotlight ->
                        ModelManagerScreen(modifier, spotlight)
                    },
                    syncSection = { modifier, spotlight ->
                        SyncSettingsScreen(
                            openVault,
                            modifier,
                            spotlight
                        )
                    }
                )

                WindowCloseQuestion(host.closeGuard)

                DamagedSettingsNotice()

                OnboardingHost()
            }
        }
    }
}

@Composable
private fun WithWebBrowser(viewModel: WebBrowserViewModel = koinViewModel(), content: @Composable () -> Unit) {
    val state by viewModel.state.collectAsState()
    CompositionLocalProvider(LocalWebBrowser provides WebBrowserControls(state, viewModel::onIntent), content)
}
