package app.notekea.shell.domain

interface WorkspaceStore {
    suspend fun read(vaultPath: String): Workspace?

    suspend fun write(vaultPath: String, workspace: Workspace)
}
