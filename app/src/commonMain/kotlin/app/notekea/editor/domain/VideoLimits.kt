package app.notekea.editor.domain

/** GitHub's limit for one file (100 MB), under which videos are kept so a vault synced there never breaks. */
object VideoLimits {
    const val MAX_BYTES = 100_000_000L
}
