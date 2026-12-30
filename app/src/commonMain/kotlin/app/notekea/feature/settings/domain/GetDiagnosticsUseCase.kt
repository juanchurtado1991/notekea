package app.notekea.feature.settings.domain

import app.notekea.core.common.StringPatterns.NEW_LINE
import app.notekea.core.logging.domain.LogStore

class GetDiagnosticsUseCase(private val getSystemDetails: GetSystemDetailsUseCase, private val logStore: LogStore) {
    suspend operator fun invoke(): String {
        val log = logStore.recentLines(count = LOG_LINES).ifEmpty { listOf(NO_LOG) }

        return (listOf(TITLE, getSystemDetails(), LOG_TITLE) + log).joinToString(NEW_LINE, postfix = NEW_LINE)
    }

    companion object {
        const val LOG_LINES = 100
        private const val TITLE = "Notekea diagnostics"
        private const val LOG_TITLE = "Recent log:"
        private const val NO_LOG = "(nothing logged yet)"
    }
}
