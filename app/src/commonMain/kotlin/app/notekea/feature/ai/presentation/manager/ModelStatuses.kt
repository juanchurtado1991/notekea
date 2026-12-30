package app.notekea.feature.ai.presentation.manager

import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.llm.domain.ModelSize

internal fun ModelManagerState.statusOf(size: ModelSize): ModelStatus {
    val session = session

    val row = rowOf(size)
    val isWhole = row?.isInstalled == true && isRerankerInstalled

    return when {
        session?.item == size -> {
            when (val progress = session.progress) {
                is InstallProgress.Failed -> ModelStatus.Failed(progress.error)
                else -> ModelStatus.Installing(progress, session.isPaused)
            }
        }

        isWhole && active == size -> {
            ModelStatus.InUse
        }

        isWhole -> {
            ModelStatus.Installed
        }

        session != null && session.progress !is InstallProgress.Failed -> {
            ModelStatus.Waiting
        }

        row?.isInstalled == true -> {
            ModelStatus.Incomplete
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
