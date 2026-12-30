package app.notekea.core.notes.data

/** Common code cannot name the driver's exception, and a bug must not pass for a database failure. */
internal expect fun isDatabaseFailure(exception: Exception): Boolean
