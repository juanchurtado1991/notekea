package app.notekea.feature.editor.di

import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.data.KtorFileDownloader
import app.notekea.core.platform.data.readCommand
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.SystemEnvironment
import app.notekea.feature.editor.data.AwtClipboardReader
import app.notekea.feature.editor.data.FfmpegInstaller
import app.notekea.feature.editor.data.FfmpegTool
import app.notekea.feature.editor.data.FfmpegVideoCompressor
import app.notekea.feature.editor.data.FfmpegVideoFrames
import app.notekea.feature.editor.data.FileKitAttachmentPicker
import app.notekea.feature.editor.data.FileUnsavedDraftStore
import app.notekea.feature.editor.data.KtorYouTubeDetails
import app.notekea.feature.editor.data.OkioNoteTimesReader
import app.notekea.feature.editor.data.WaylandClipboardReader
import app.notekea.feature.editor.domain.attachments.AttachmentPicker
import app.notekea.feature.editor.domain.attachments.ClipboardReader
import app.notekea.feature.editor.domain.attachments.VideoCompressor
import app.notekea.feature.editor.domain.attachments.YouTubeDetails
import app.notekea.feature.editor.domain.note.NoteTimesReader
import app.notekea.feature.editor.domain.note.UnsavedDraftStore
import java.nio.file.Path
import kotlin.time.Duration.Companion.seconds
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose

// On Wayland the owner of a copied image never answers Java, so give up sooner.
private val WAYLAND_SELECTION_TIMEOUT = 1.seconds

private const val YOUTUBE_FOLDER = "youtube"

private const val FFMPEG_FOLDER = "ffmpeg"
private const val COMPRESSING_FOLDER = "compressing"

private const val UNSAVED_FOLDER = "unsaved"

val jvmEditorModule = module {
    single<AttachmentPicker> { FileKitAttachmentPicker() }

    single(qualifier = named<KtorYouTubeDetails>()) { KtorYouTubeDetails.client() } onClose {
        it?.close()
    }

    single {
        val appData = get<PlatformConventions>().appDataDirectory

        val system = when (get<PlatformConventions>().operatingSystem) {
            OperatingSystem.LINUX -> "linux"
            OperatingSystem.MACOS -> "macosx"
            OperatingSystem.WINDOWS -> "windows"
        }

        FfmpegInstaller(
            archives = ArchiveInstaller(
                client = get(qualifier = named<KtorFileDownloader>()),
                root = Path.of(appData, FFMPEG_FOLDER),
                dispatchers = get()
            ),
            tool = FfmpegTool.of(system = system, architecture = System.getProperty("os.arch").orEmpty())
        )
    }

    single<VideoCompressor> {
        FfmpegVideoCompressor(
            installer = get(),
            workFolder = Path.of(get<PlatformConventions>().appDataDirectory, COMPRESSING_FOLDER),
            dispatchers = get()
        )
    }

    single { FfmpegVideoFrames(installer = get(), dispatchers = get()) }

    single<YouTubeDetails> {
        KtorYouTubeDetails(
            client = get(qualifier = named<KtorYouTubeDetails>()),
            fileSystem = FileSystem.SYSTEM,
            folder = get<PlatformConventions>().appDataDirectory.toPath() / YOUTUBE_FOLDER,
            dispatchers = get()
        )
    }

    single<ClipboardReader> {
        val isWayland = get<PlatformConventions>().operatingSystem == OperatingSystem.LINUX &&
            get<SystemEnvironment>().environmentVariable(name = WaylandClipboardReader.WAYLAND_DISPLAY) != null

        if (isWayland) {
            WaylandClipboardReader(
                primary = AwtClipboardReader(selectionTimeout = WAYLAND_SELECTION_TIMEOUT),
                readCommand = ::readCommand
            )
        } else {
            AwtClipboardReader()
        }
    }

    single<NoteTimesReader> {
        OkioNoteTimesReader(fileSystem = FileSystem.SYSTEM, dispatchers = get())
    }

    single<UnsavedDraftStore> {
        FileUnsavedDraftStore(
            fileSystem = FileSystem.SYSTEM,
            folder = get<PlatformConventions>().appDataDirectory.toPath() / UNSAVED_FOLDER,
            dispatchers = get()
        )
    }
}
