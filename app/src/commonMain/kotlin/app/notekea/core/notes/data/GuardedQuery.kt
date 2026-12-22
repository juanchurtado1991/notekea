package app.notekea.core.notes.data

import co.touchlab.kermit.Logger

/** What [query] answers; a failing database is logged as [failureMessage] and answers [fallback]. */
internal fun <T> guarded(
    logger: Logger,
    failureMessage: String,
    fallback: T,
    query: () -> T
): T = try {
    query()
} catch (exception: Exception) {
    if (!isDatabaseFailure(exception)) throw exception
    logger.w(exception) { failureMessage }
    fallback
}
