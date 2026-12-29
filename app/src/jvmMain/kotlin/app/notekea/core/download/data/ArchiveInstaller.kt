package app.notekea.core.download.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.DownloadFilesUseCase
import app.notekea.core.download.domain.InstallProgress
import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipFile
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively

/**
 * Installs an [ArchivedProgram] in [root]: its archive is downloaded and checked as any file, and only then unpacked;
 * the program counts as installed once a mark is written after its last file. [root] is its alone: what another
 * version left there is deleted when the first program is asked for. Two versions of Notekea open at once therefore
 * delete each other's, which is accepted, as it is rare and only costs a download.
 */
class ArchiveInstaller(
    client: HttpClient,
    private val root: Path,
    private val dispatchers: AppDispatchers
) {
    private val logger = Logger.withTag(LOG_TAG)
    private val folder = DownloadFolder(root)
    private val isSwept = AtomicBoolean()
    private val storage = NioDownloadStorage(folder, dispatchers)
    private val downloadFiles = DownloadFilesUseCase(
        storage,
        KtorFileDownloader(client, folder, dispatchers)
    )

    /** Where [program] is installed, or null when it is not. */
    fun installed(program: ArchivedProgram): Path? {
        sweep(program)
        val home = root.resolve(program.version)
        return home.resolve(program.program).takeIf { Files.isRegularFile(home.resolve(MARK)) }
    }

    @OptIn(ExperimentalPathApi::class)
    private fun sweep(program: ArchivedProgram) {
        if (isSwept.getAndSet(true)) return
        val archive = program.archive
        val current = setOf(root.resolve(program.version), folder.installed(archive), folder.partial(archive))

        root
            .toFile()
            .listFiles()
            .orEmpty()
            .map { it.toPath() }
            .filter { it !in current }
            // One a program still holds goes the next time.
            .forEach { runCatching { it.deleteRecursively() } }
    }

    /** Downloads [program] from where it stopped, checks it and unpacks it. */
    fun install(program: ArchivedProgram): Flow<InstallProgress> = flow {
        downloadFiles(listOf(program.archive)).collect { progress ->
            val isDownloaded = progress == InstallProgress.Installed
            emit(if (isDownloaded) unpacked(program) else progress)
        }
    }.flowOn(dispatchers.io)

    /** Deletes what is installed and what is downloaded of it; what the disk keeps, as a file in use, stays. */
    @OptIn(ExperimentalPathApi::class)
    suspend fun delete() = withContext(dispatchers.io) {
        try {
            root.deleteRecursively()
        } catch (exception: IOException) {
            logger.w(exception) { "What was installed could not be deleted whole" }
        }
    }

    private suspend fun unpacked(program: ArchivedProgram): InstallProgress = try {
        unpack(program)
        storage.delete(program.archive)
        InstallProgress.Installed
    } catch (exception: IOException) {
        logger.w(exception) { "${program.archive.fileName} could not be unpacked" }
        InstallProgress.Failed(DownloadError.Storage)
    }

    private fun unpack(program: ArchivedProgram) {
        val home = Files.createDirectories(root.resolve(program.version)).toRealPath()
        val prefix = "${program.folderInside}/"

        ZipFile(folder.installed(program.archive).toFile()).use { zip ->
            zip
                .entries()
                .asSequence()
                .filter { !it.isDirectory && it.name.startsWith(prefix) && program.isWanted(it.name) }
                .forEach { entry ->
                    val target = home.resolve(entry.name.removePrefix(prefix)).normalize()
                    if (!target.startsWith(home)) throw IOException("An entry leaves the folder")
                    Files.createDirectories(target.parent)

                    zip.getInputStream(entry).use {
                        Files.copy(it, target, StandardCopyOption.REPLACE_EXISTING)
                    }
                }
        }

        home.resolve(program.program).toFile().setExecutable(true)
        Files.writeString(home.resolve(MARK), program.archive.sha256)
    }

    private companion object {
        const val LOG_TAG = "ArchiveInstaller"
        const val MARK = "installed"
    }
}
