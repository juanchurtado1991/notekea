package app.notekea.autotest

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.notekea.NotekeaAppLocals
import app.notekea.NotekeaRoot
import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.common.Outcome
import app.notekea.core.designsystem.platform.WindowCloseGuard
import app.notekea.core.download.data.DownloadFolder
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.logging.domain.TextClipboard
import app.notekea.core.notes.domain.files.FileOpener
import app.notekea.core.notes.domain.files.FileRevealer
import app.notekea.core.notes.domain.files.KnownFileOpener
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.ui.environment.AppEnvironment
import app.notekea.core.ui.shortcuts.ShortcutDispatcher
import app.notekea.core.ui.window.WindowHost
import app.notekea.core.web.domain.BrowserInstaller
import app.notekea.di.desktopModules
import app.notekea.feature.ai.data.JvmHardwareProbe
import app.notekea.feature.ai.domain.ActiveModelStore
import app.notekea.feature.ai.domain.HardwareProbe
import app.notekea.feature.clips.data.ChromiumPageFetcher
import app.notekea.feature.clips.data.browser.ChromiumInstaller
import app.notekea.feature.clips.domain.article.PageFetcher
import app.notekea.feature.editor.domain.attachments.AttachmentPicker
import app.notekea.feature.meetings.domain.MeetingSound
import app.notekea.feature.meetings.domain.SpeechReader
import app.notekea.feature.settings.domain.update.PublishedVersion
import app.notekea.feature.settings.domain.update.ReleaseSource
import app.notekea.feature.sync.domain.VaultSync
import app.notekea.feature.sync.domain.VaultSyncs
import app.notekea.feature.tree.data.RecordedTrash
import app.notekea.feature.tree.data.VaultFolderTrash
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.feature.vault.domain.FolderPicker
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose

class CaseApp(private val appData: Path, val vaults: Path) : AutoCloseable {
    val home: Path = appData.resolveSibling(HOME)
    val linkOpener = RecordingLinkOpener()
    val clipboard = RecordingTextClipboard()
    private var isClosed = false

    val folderPicker = ScriptedFolderPicker()
    val attachmentPicker = ScriptedAttachmentPicker()
    val fileOpener = RecordingFileOpener()
    val fileRevealer = RecordingFileRevealer()

    private val viewModels = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    private val koin: Koin
    private val host: WindowHost

    init {
        // The data folder must exist before the database and the settings open there.
        Files.createDirectories(appData)
        Files.createDirectories(home.resolve(DOCUMENTS))

        koin = startKoin { modules(desktopModules + overrides()) }.koin

        // Written once per data folder, so a case asking for the welcome again still gets it after a relaunch.
        val welcomeMarker = appData.resolve(WELCOME_MARKER)

        if (!Files.exists(welcomeMarker)) {
            startPastWelcomeInEnglish()
            Files.createFile(welcomeMarker)
        }

        host = WindowHost(conventions = koin.get())
    }

    val closeGuard: WindowCloseGuard get() = host.closeGuard
    val shortcuts: ShortcutDispatcher get() = host.shortcuts

    val windowTitle: String get() = host.title

    /** Call before the chat shows, which looks at the model then. */
    fun useChatModel() {
        val size = requireNotNull(ChatModels.preferred()) { "No chat model is on this machine" }

        ChatModels.install(size = size, folder = koin.get<DownloadFolder>().root)

        runBlocking { koin.get<ActiveModelStore>().save(size = size) }
    }

    fun removeBrowser() = koin.get<StandInBrowser>().remove()

    /** Call before what looks at the computer shows. */
    fun useSmallComputer() = koin.get<StandInHardware>().shrink()

    /** The next meeting will not be written. */
    fun breakSpeechOnce() = koin.get<StandInSpeechReader>().breakOnce()

    private fun startPastWelcomeInEnglish() {
        runBlocking {
            koin.get<AppPreferencesStore>().update {
                it.copy(AppLanguage.ENGLISH, hasSeenWelcome = true)
            }
        }
    }

    fun setWelcomeSeen(isSeen: Boolean) {
        runBlocking {
            koin.get<AppPreferencesStore>().update { it.copy(hasSeenWelcome = isSeen) }
        }
    }

    fun syncOf(name: String): VaultSync = koin.get<VaultSyncs>().of(vaultPath = vaultPath(name = name))

    fun vaultPath(name: String): String = vaults.resolve(name).toString()

    @Composable
    fun Content() {
        val environment = remember { koin.get<AppEnvironment>() }

        NotekeaAppLocals(
            environment = environment,
            initialAppearance = Appearance(),
            initialPreferences = AppPreferences()
        ) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides viewModels) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onPreviewKeyEvent(onPreviewKeyEvent = shortcuts::dispatch)
                        .holdingKeyboard()
                ) {
                    NotekeaRoot(host = host, onClose = { CaseApps.quit(vaults = vaults, whileClosed = {}) })
                }
            }
        }
    }

    /**
     * Only what is focused gets keys here, unlike the app's window, so shortcuts would be lost with nothing focused.
     */
    @Composable
    private fun Modifier.holdingKeyboard(): Modifier {
        val scope = rememberCoroutineScope()
        val window = remember { FocusRequester() }
        val isHeld = remember { mutableStateOf(false) }

        return focusRequester(focusRequester = window)
            .onFocusChanged { focus ->
                isHeld.value = focus.hasFocus

                if (!focus.hasFocus) {
                    scope.launch { if (!isHeld.value) window.requestFocus() }
                }
            }.focusable()
    }

    override fun close() {
        if (isClosed) return
        isClosed = true
        viewModels.viewModelStore.clear()
        stopKoin()
    }

    private fun overrides() = module {
        single<PlatformConventions> {
            get<ResolvePlatformConventionsUseCase>().invoke().copy(
                appDataDirectory = appData.toString(),
                homeDirectory = home.toString()
            )
        }

        single<FolderPicker> { folderPicker }
        single<AttachmentPicker> { attachmentPicker }
        single<FileOpener> { KnownFileOpener(fileOpener, fileRevealer) }
        single<LinkOpener> { linkOpener }
        single<FileRevealer> { fileRevealer }
        single<TextClipboard> { clipboard }
        single<ReleaseSource> { ReleaseSource { Outcome.Success(NEWEST_VERSION) } }
        single {
            StandInBrowser(real = get<ChromiumInstaller>(), dispatchers = get())
        } onClose { it?.close() } bind BrowserInstaller::class

        single {
            StandInHardware(real = get<JvmHardwareProbe>())
        } bind HardwareProbe::class

        single<MeetingSound> { StandInMeetingSound() }
        single { StandInSpeechReader() } bind SpeechReader::class

        single<PageFetcher> { StandInDocsSite(real = get<ChromiumPageFetcher>(), browser = get()) }

        single<Trash> {
            val trash = VaultFolderTrash(fileSystem = FileSystem.SYSTEM, dispatchers = get(), locks = get())
            RecordedTrash(trash = trash, removals = get())
        }

        if (!hasBundledModel()) {
            single<TextEmbedder> { StandInTextEmbedder() }
        }
    }

    private fun hasBundledModel(): Boolean {
        val resources = System.getProperty(RESOURCES_PROPERTY) ?: return false

        return Files.isRegularFile(Path.of(resources, LlamaTextEmbedder.MODEL_FOLDER, LlamaTextEmbedder.MODEL_FILE))
    }

    companion object {
        // Above any version under test, and never asked of GitHub.
        internal val NEWEST_VERSION = PublishedVersion(99, 0, 0)
        private const val HOME = "home"
        private const val WELCOME_MARKER = "welcome-seen-by-default"
        private const val DOCUMENTS = "Documents"
        private const val RESOURCES_PROPERTY = "compose.application.resources.dir"
    }
}
