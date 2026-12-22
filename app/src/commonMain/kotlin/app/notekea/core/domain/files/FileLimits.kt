package app.notekea.core.domain.files

/**
 * GitHub's limit for one file, 100 MiB: a push holding a larger one is refused. Videos are kept under it and sync
 * leaves larger files out, so a vault synced there never breaks.
 */
object FileLimits {
    const val MAX_SYNCED_BYTES = 100L * 1024 * 1024
}
