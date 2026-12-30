package app.notekea.feature.search.domain.index

import app.notekea.core.common.files.RelativePath

class FakeIndexStateStore : IndexStateStore {
    val states = mutableMapOf<String, MutableMap<RelativePath, IndexedNote>>()
    var isClearRefused = false

    override suspend fun read(vaultPath: String): List<IndexedNote> = states[vaultPath]
        .orEmpty()
        .values
        .toList()

    override suspend fun save(vaultPath: String, note: IndexedNote) {
        states.getOrPut(key = vaultPath) { mutableMapOf() }[note.file.path] = note
    }

    override suspend fun delete(vaultPath: String, path: RelativePath) {
        states[vaultPath]?.remove(key = path)
    }

    override suspend fun clear(vaultPath: String): Boolean {
        if (isClearRefused) return false
        states.remove(vaultPath)
        return true
    }
}
