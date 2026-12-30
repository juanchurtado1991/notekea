package app.notekea.core.domain.files

/** GitHub refuses a push holding a file over 100 MiB. */
object FileLimits {
    const val MAX_SYNCED_BYTES = 100L * 1024 * 1024
}
