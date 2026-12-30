package app.notekea.feature.ai.presentation.manager

import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.llm.domain.ModelSize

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

internal fun ModelManagerState.freedBy(row: ModelRow): Long {
    val isLast = models.none {
        it.isInstalled && it.size != row.size
    }

    return row.downloadBytes + if (isLast && isRerankerInstalled) rerankerBytes else 0L
}
