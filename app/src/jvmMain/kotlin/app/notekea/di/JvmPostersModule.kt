package app.notekea.di

import app.notekea.core.common.files.RelativePath
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.documents.domain.PdfPages
import app.notekea.feature.editor.data.DesktopFilePosters
import app.notekea.feature.editor.data.FfmpegVideoFrames
import app.notekea.feature.editor.domain.attachments.FilePosters
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.core.scope.Scope
import org.koin.dsl.module

private const val POSTERS_FOLDER = "posters"

private const val PAGE_SCALE = 0.4f

val jvmPostersModule = module {
    single<FilePosters> { filePosters() }
}

/** Without videos no poster is made, so Auto-Test cases never download FFmpeg. */
fun Scope.filePosters(withVideos: Boolean = true): FilePosters {
    val pdfPages = get<PdfPages>()
    val frames = get<FfmpegVideoFrames>()

    return DesktopFilePosters(
        fileSystem = FileSystem.SYSTEM,
        folder = get<PlatformConventions>().appDataDirectory.toPath() / POSTERS_FOLDER,
        pdfPage = { vaultPath, path ->
            firstPage(pdfPages = pdfPages, vaultPath = vaultPath, path = path)
        },
        videoFrame = { file, seconds ->
            if (withVideos) {
                frames.frameAt(file = file, seconds = seconds)
            } else {
                null
            }
        },
        dispatchers = get()
    )
}

private suspend fun firstPage(
    pdfPages: PdfPages,
    vaultPath: String,
    path: RelativePath
): ByteArray? {
    val page = pdfPages.render(vaultPath = vaultPath, path = path, page = 0, scale = PAGE_SCALE)
    pdfPages.release(vaultPath = vaultPath, path = path)
    return page.valueOrNull()
}
