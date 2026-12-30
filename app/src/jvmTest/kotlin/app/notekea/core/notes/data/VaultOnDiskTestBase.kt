package app.notekea.core.notes.data

import app.notekea.core.common.FakeAppDispatchers
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlinx.coroutines.test.StandardTestDispatcher

abstract class VaultOnDiskTestBase {
    protected val testDispatcher = StandardTestDispatcher()
    protected val dispatchers = FakeAppDispatchers(testDispatcher)
    protected val vault: Path = Files.createTempDirectory("notekea-on-disk")
    protected val vaultPath = vault.toString()

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }
}
