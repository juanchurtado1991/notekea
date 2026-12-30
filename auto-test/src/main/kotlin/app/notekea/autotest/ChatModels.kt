package app.notekea.autotest

import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.ai.data.BundledModelCatalogSource
import app.notekea.feature.ai.domain.ModelCatalog
import com.testbuddy.Precondition
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.runBlocking

object ChatModels {
    private const val FOLDER_PROPERTY = "notekea.autotest.chatModels"
    private const val QA_MODELS = "models"
    private const val MISSING = "un modelo de chat: descarga Compacto en Ajustes → Modelo de IA de Notekea QA"

    private val catalog: ModelCatalog by lazy {
        runBlocking { BundledModelCatalogSource(JvmAppDispatchers()).load() }
    }

    val any = Precondition(MISSING) {
        preferred() != null
    }

    fun preferred(): ModelSize? = ModelSize.entries.firstOrNull { has(it) }

    fun install(size: ModelSize, folder: Path) {
        Files.createDirectories(folder)
        filesOf(size = size).forEach { link(it, folder) }
    }

    private fun has(size: ModelSize): Boolean = filesOf(size = size).all { file ->
        val path = source().resolve(file.fileName)
        Files.isRegularFile(path) && Files.size(path) == file.sizeBytes
    }

    private fun filesOf(size: ModelSize): List<DownloadFile> = catalog
        .models
        .filter { it.size == size }
        .map { it.file } + catalog.reranker

    private fun source(): Path = System.getProperty(FOLDER_PROPERTY)?.let { Path.of(it) }
        ?: QaAppData.current().resolve(QA_MODELS)

    private fun link(file: DownloadFile, folder: Path) {
        val from = source().resolve(file.fileName)
        val to = folder.resolve(file.fileName)
        if (Files.exists(to)) return

        try {
            Files.createLink(to, from)
        } catch (_: IOException) {
            try {
                Files.createSymbolicLink(to, from)
            } catch (_: IOException) {
                Files.copy(from, to)
            }
        } catch (_: UnsupportedOperationException) {
            Files.copy(from, to)
        }
    }
}
