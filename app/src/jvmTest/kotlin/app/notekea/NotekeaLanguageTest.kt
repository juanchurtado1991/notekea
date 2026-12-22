package app.notekea

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.use
import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.platform.domain.SystemAccent
import app.notekea.core.platform.domain.SystemAppearance
import app.notekea.core.platform.domain.SystemMotion
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.platform.AppEnvironment
import app.notekea.core.presentation.platform.AppLocale
import app.notekea.resources.Res
import app.notekea.resources.settings_language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.stringResource
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A language picked in Settings shows at once, everywhere, without losing what the screens remember. */
class NotekeaLanguageTest {
    private val clock = SceneClock()
    private val store = FakeAppPreferencesStore(AppPreferences(AppLanguage.ENGLISH))
    private val shown = mutableListOf<String>()
    private val remembered = mutableSetOf<Any>()

    @AfterTest
    fun tearDown() {
        AppLocale.apply(AppLanguage.SYSTEM)
    }

    @Test
    fun `picking Spanish shows Spanish words at once and keeps what was remembered`() {
        render(AppPreferences(AppLanguage.ENGLISH)) { scene ->
            runBlocking {
                store.update { it.copy(AppLanguage.SPANISH) }
            }

            clock.settle(scene)
        }

        assertEquals(
            listOf("Language", "Idioma", "1"),
            listOf(shown.first(), shown.last(), remembered.size.toString())
        )
    }

    @Test
    fun `the first frame is already in the language kept`() {
        val kept = AppPreferences(AppLanguage.SPANISH)
        runBlocking { store.update { kept } }

        render(kept)

        assertEquals(setOf("Idioma"), shown.toSet())
    }

    private fun render(kept: AppPreferences, then: (ImageComposeScene) -> Unit = {}) {
        UiThread.run {
            ImageComposeScene(width = SIZE, height = SIZE) {
                NotekeaAppLocals(
                    environment(),
                    Appearance(),
                    kept
                ) { LanguageLabel() }
            }.use { scene ->
                clock.settle(scene)
                then(scene)
            }
        }
    }

    @Composable
    private fun LanguageLabel() {
        val text = stringResource(Res.string.settings_language)
        val kept = remember { Any() }

        SideEffect {
            shown += text
            remembered += kept
        }
    }

    private fun environment() = AppEnvironment(
        object : SystemAppearance {
            override fun observeDarkTheme(): Flow<Boolean?> = flowOf(false)
        },
        systemAccent = object : SystemAccent {
            override suspend fun read(): Long? = null
        },
        systemMotion = object : SystemMotion {
            override suspend fun isReduced(): Boolean = false
        },
        systemEnvironment = FakeSystemEnvironment(
            "Linux",
            "/home/ana"
        ),
        appearanceStore = FakeAppearanceStore(Appearance()),
        preferencesStore = store
    )

    private companion object {
        const val SIZE = 100
    }
}
