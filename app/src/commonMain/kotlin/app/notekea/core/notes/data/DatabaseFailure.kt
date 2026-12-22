package app.notekea.core.notes.data

/**
 * Whether [exception] is the database failing; common code cannot name the driver's exception, and a bug must not pass
 * for one.
 */
internal expect fun isDatabaseFailure(exception: Exception): Boolean
