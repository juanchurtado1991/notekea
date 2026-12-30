package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.feature.sync.domain.GitRepository
import app.notekea.feature.sync.domain.SyncError

internal object SyncCycle {
    private const val MESSAGE = "Notekea: notes changed"

    suspend fun run(repository: GitRepository, vaultPath: String, token: String?): SyncError? {
        repository
            .commitAll(vaultPath, MESSAGE)
            .errorOrNull()
            ?.let {
                return it
            }

        repeat(2) { attempt ->
            repository
                .pull(vaultPath, token)
                .errorOrNull()
                ?.let {
                    return it
                }

            val pushed = repository.push(vaultPath, token)

            if (pushed is Outcome.Success) return null

            // Only a push refused by Git (the remote may have moved meanwhile) is worth one more pull.
            val error = (pushed as Outcome.Failure).error
            val isFinal = attempt == 1 || (error !is SyncError.Failed && error !is SyncError.Refused)
            if (isFinal) return error
        }

        return null
    }
}
