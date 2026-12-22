package app.notekea.autotest

/** One smoke case: its [id] and how the Auto-Test checks it ([checkedBy]). */
data class SmokeCase(
    val id: String,
    val checkedBy: String
)
