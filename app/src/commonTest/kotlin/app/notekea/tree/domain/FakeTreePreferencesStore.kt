package app.notekea.tree.domain

import app.notekea.core.notes.domain.Gate

/**
 * Preferences in memory; [failure] makes reading throw, as an unexpected bug would, and [writeFailure] saving, as a
 * settings file that cannot be written does; [gate] holds the writes.
 */
class FakeTreePreferencesStore : TreePreferencesStore {
    val saved = mutableListOf<TreePreferences>()
    var stored: TreePreferences = TreePreferences.DEFAULT
    var failure: Throwable? = null
    var writeFailure: Throwable? = null
    val gate = Gate()

    override suspend fun read(vaultPath: String): TreePreferences {
        failure?.let {
            throw it
        }

        return stored
    }

    override suspend fun write(vaultPath: String, preferences: TreePreferences) {
        gate.pass()

        writeFailure?.let {
            throw it
        }

        stored = preferences
        saved += preferences
    }
}
