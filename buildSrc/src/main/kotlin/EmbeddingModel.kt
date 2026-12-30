import org.gradle.api.Project
import org.gradle.api.file.RegularFile
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.TaskProvider

object EmbeddingModel {
    const val FILE_NAME = "granite-embedding-107m-multilingual-Q8_0.gguf"
    const val URL =
        "https://huggingface.co/bartowski/granite-embedding-107m-multilingual-GGUF/resolve/" +
            "52fed1c818636b7cb8c4e4e3ae73189efeb78081/$FILE_NAME"
    const val SHA_256 = "15691dfe830257f569a1e3521977351d16eac18e48e414908dc98ed9b8455e07"

    const val RESOURCE_FOLDER = "models"

    const val TEST_PROPERTY = "notekea.embedding.model"

    const val COMMON_RESOURCES = "common"

    fun registerDownload(project: Project): TaskProvider<DownloadVerifiedFileTask> =
        project.tasks.register(TASK, DownloadVerifiedFileTask::class.java) {
            description = "Downloads the bundled embedding model and checks its SHA-256"
            url.set(URL)
            sha256.set(SHA_256)
            file.set(file(project))
        }

    fun file(
        project: Project
    ): RegularFile = project.rootProject.layout.projectDirectory
        .file(".gradle/models/$FILE_NAME")

    fun appResources(project: Project): TaskProvider<Sync> =
        project.tasks.register("embeddingModelResources", Sync::class.java) {
            dependsOn(DOWNLOAD_TASK_PATH)
            from(file(project))
            into(
                project.layout.buildDirectory.dir(
                    "app-resources/$COMMON_RESOURCES/$RESOURCE_FOLDER"
                )
            )
        }

    private const val DOWNLOAD_TASK_PATH = ":app:downloadEmbeddingModel"
    private const val TASK = "downloadEmbeddingModel"
}
