package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

/**
 * What an [option] of a question back stands for: a [note] by its path, or the [line] of it under [section], for one
 * [item] added.
 */
@GhostSerialization
data class StoredChosen(
    val option: String,
    val note: String,
    val line: String? = null,
    val section: String = "",
    val item: String? = null
)
