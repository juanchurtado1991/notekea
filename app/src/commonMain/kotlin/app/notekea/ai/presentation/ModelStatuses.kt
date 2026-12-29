package app.notekea.ai.presentation

import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.llm.domain.ModelSize

/** Where [size] stands: its installation first, then whether it is on the disk and in use. */
internal fun ModelManagerState.statusOf(size: ModelSize): ModelStatus {
    val session = session

    val row = rowOf(size)

    return when {
        session?.item == size -> {
            when (val progress = session.progress) {
                is InstallProgress.Failed -> ModelStatus.Failed(progress.error)
                else -> ModelStatus.Installing(progress, session.isPaused)
            }
        }

        row?.isInstalled == true && active == size -> {
            ModelStatus.InUse
        }

        row?.isInstalled == true -> {
            ModelStatus.Installed
        }

        session != null && session.progress !is InstallProgress.Failed -> {
            ModelStatus.Waiting
        }

        else -> {
            ModelStatus.NotInstalled
        }
    }
}

/** The disk space deleting [row] frees: its file, and the reranker's when no other chat model is installed. */
internal fun ModelManagerState.freedBy(row: ModelRow): Long {
    val isLast = models.none {
        it.isInstalled && it.size != row.size
    }

    return row.downloadBytes + if (isLast && isRerankerInstalled) rerankerBytes else 0L
}
