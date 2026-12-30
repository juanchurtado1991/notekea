package app.notekea.feature.sync.data

internal class FolderUnreadable(val folder: String) : IllegalStateException("$CANNOT_READ $folder") {
    private companion object {
        const val CANNOT_READ = "This folder of the vault cannot be read:"
    }
}
