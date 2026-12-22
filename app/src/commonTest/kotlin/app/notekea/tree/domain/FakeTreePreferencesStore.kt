package app.notekea.tree.domain

import app.notekea.core.notes.domain.Gate

/** Preferences in memory; [failure] makes reading throw, as an unexpected bug would; [gate] holds the writes. */
class FakeTreePreferencesStore : TreePreferencesStore {
    val saved = mutableListOf<TreePreferences>()
    var stored: TreePreferences = TreePreferences.DEFAULT
    var failure: Throwable? = null
    val gate = Gate()

    override suspend fun read(vaultPath: String): TreePreferences {
        failure?.let {
            throw it
        }

        return stored
    }

    override suspend fun write(vaultPath: String, preferences: TreePreferences) {
        gate.pass()
        stored = preferences
        saved += preferences
    }
}
