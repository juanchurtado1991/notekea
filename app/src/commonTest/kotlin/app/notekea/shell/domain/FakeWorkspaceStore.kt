package app.notekea.shell.domain

import app.notekea.core.notes.domain.Gate
import kotlinx.coroutines.delay

class FakeWorkspaceStore : WorkspaceStore {
    val workspaces = mutableMapOf<String, Workspace>()
    val gate = Gate()
    val writeMillis = ArrayDeque<Long>()

    var failure: Throwable? = null

    override suspend fun read(vaultPath: String): Workspace? {
        gate.pass()
        return workspaces[vaultPath]
    }

    override suspend fun write(vaultPath: String, workspace: Workspace) {
        gate.pass()

        failure?.let {
            throw it
        }

        writeMillis.removeFirstOrNull()?.let { delay(it) }

        workspaces[vaultPath] = workspace
    }
}
