package app.notekea.autotest

import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.platform.data.PropertiesFileSettingsFactory
import app.notekea.core.preferences.data.SettingsAppPreferencesStore
import app.notekea.core.preferences.domain.AppLanguage
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.runBlocking

object QaLanguage {
    fun startInSpanishOnce(folder: Path) {
        val marker = folder.resolve(MARKER)
        if (Files.exists(marker)) return

        Files.createDirectories(folder)

        val store = SettingsAppPreferencesStore(
            PropertiesFileSettingsFactory(folder.toString()).create(),
            JvmAppDispatchers()
        )

        runBlocking {
            store.update { it.copy(AppLanguage.SPANISH) }
        }

        Files.createFile(marker)
    }

    private const val MARKER = "qa-language-set"
}
