package app.notekea.feature.tree.domain.tree

import app.notekea.core.notes.domain.Gate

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
