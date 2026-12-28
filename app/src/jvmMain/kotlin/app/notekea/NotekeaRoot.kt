package app.notekea

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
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
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.ai.presentation.ModelManagerScreen
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.presentation.designsystem.components.FocusVisibility
import app.notekea.core.presentation.designsystem.components.LocalFocusVisibility
import app.notekea.core.presentation.designsystem.components.followsFocusInput
import app.notekea.core.presentation.designsystem.theme.LocalAppearance
import app.notekea.core.presentation.designsystem.theme.LocalSystemAccent
import app.notekea.core.presentation.designsystem.theme.LocalSystemDarkTheme
import app.notekea.core.presentation.designsystem.theme.LocalSystemReduceMotion
import app.notekea.core.presentation.platform.AppEnvironment
import app.notekea.core.presentation.platform.AppLocale
import app.notekea.core.presentation.platform.AppVersionDefaults
import app.notekea.core.presentation.platform.DesktopVideoPlayer
import app.notekea.core.presentation.platform.LinkOpening
import app.notekea.core.presentation.platform.LocalAppPreferences
import app.notekea.core.presentation.platform.LocalAppVersion
import app.notekea.core.presentation.platform.LocalFileDrop
import app.notekea.core.presentation.platform.LocalPlatformConventions
import app.notekea.core.presentation.platform.LocalResizePointerIcon
import app.notekea.core.presentation.platform.LocalShortcutDispatcher
import app.notekea.core.presentation.platform.LocalVideoPlayer
import app.notekea.core.presentation.platform.LocalWindowCloseGuard
import app.notekea.core.presentation.platform.LocalWindowDialogs
import app.notekea.core.presentation.platform.UiZoom
import app.notekea.core.presentation.platform.WindowCloseQuestion
import app.notekea.core.presentation.platform.WindowCloseShortcuts
import app.notekea.core.presentation.platform.WindowHost
import app.notekea.core.presentation.platform.WindowsTitleBarTheme
import app.notekea.core.presentation.platform.awtFileDrop
import app.notekea.core.web.presentation.LocalWebBrowser
import app.notekea.core.web.presentation.WebBrowserControls
import app.notekea.core.web.presentation.WebBrowserViewModel
import app.notekea.shell.presentation.VaultWindow
import app.notekea.shell.presentation.onboarding.OnboardingHost
import app.notekea.shell.presentation.workspace.WindowDialogsHost
import app.notekea.sync.presentation.SyncSettingsScreen
import app.notekea.tree.presentation.view.VaultScope
import app.notekea.vault.presentation.welcome.WelcomeContent
import app.notekea.vault.presentation.welcome.WelcomePreviewData
import app.notekea.vault.presentation.welcome.WelcomeScreen
import org.koin.compose.viewmodel.koinViewModel
import java.awt.Cursor

private const val PREVIEW_TEXT = "Every window of the app"

/*
 * Static, so a new language recomposes every scope under it, windows and dialogs included, keeping what they remember:
 * Compose's resources read the locale only when they recompose.
 */
private val LocalLanguage = staticCompositionLocalOf { AppLanguage.SYSTEM }

/**
 * What every window reads: system theme and reduced motion, the kept appearance, file drop, resize cursor and version.
 */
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

    // The replies' languages are read once before anything shows, as each changes the default locale for a moment.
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

/**
 * The whole window's content, in the real window and in an Auto-Test case, which differ only in [host] and [onClose].
 */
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
    // Settings → Sync is about the open vault, and Settings opens over the welcome screen too.
    var openVault by remember { mutableStateOf<String?>(null) }

    App {
        // In the theme, whose colors its banner takes.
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

                // The first-run welcome over everything, until it is finished or skipped (5.1).
                OnboardingHost()
            }
        }
    }
}

// The browser web pages are read with, one for every screen of the window.
@Composable
private fun WithWebBrowser(viewModel: WebBrowserViewModel = koinViewModel(), content: @Composable () -> Unit) {
    val state by viewModel.state.collectAsState()
    CompositionLocalProvider(LocalWebBrowser provides WebBrowserControls(state, viewModel::onIntent), content)
}

@Preview
@Composable
private fun NotekeaAppLocalsPreview() {
    AppLocals(
        false,
        Appearance(),
        AppVersionDefaults.PREVIEW,
        { Text(PREVIEW_TEXT) },
        false
    )
}

@Preview
@Composable
private fun NotekeaRootPreview() {
    App {
        WelcomeContent(
            WelcomePreviewData.state(),
            {},
            { _, _ -> }
        )
    }
}
