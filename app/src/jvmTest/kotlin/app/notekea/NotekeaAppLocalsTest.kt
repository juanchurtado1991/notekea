package app.notekea

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.use
import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.platform.domain.SystemAccent
import app.notekea.core.platform.domain.SystemAppearance
import app.notekea.core.platform.domain.SystemMotion
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.theme.LocalAppearance
import app.notekea.core.presentation.designsystem.theme.LocalSystemDarkTheme
import app.notekea.core.presentation.designsystem.theme.LocalSystemReduceMotion
import app.notekea.core.presentation.platform.AppEnvironment
import app.notekea.core.presentation.platform.FileDropHandlers
import app.notekea.core.presentation.platform.LocalAppVersion
import app.notekea.core.presentation.platform.LocalFileDrop
import app.notekea.core.presentation.platform.LocalResizePointerIcon
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** What every window reads comes from one place, which the Auto-Test's cases share with the app. */
class NotekeaAppLocalsTest {
    private val appearance = Appearance(ColorTheme.FOREST)
    private val environment = AppEnvironment(
        object : SystemAppearance {
            override fun observeDarkTheme(): Flow<Boolean?> = flowOf(true)
        },
        systemAccent = object : SystemAccent {
            override suspend fun read(): Long? = null
        },
        systemMotion = object : SystemMotion {
            override suspend fun isReduced(): Boolean = true
        },
        systemEnvironment = FakeSystemEnvironment(
            "Linux",
            "/home/ana"
        ),
        appearanceStore = FakeAppearanceStore(appearance),
        preferencesStore = FakeAppPreferencesStore()
    )

    @Test
    fun `the windows read the system, the kept appearance, the version and the desktop's parts`() {
        var seen: List<Any?> = emptyList()
        var cursor: PointerIcon = PointerIcon.Hand
        var fileDrop: Modifier = Modifier

        render {
            seen = listOf(
                LocalSystemDarkTheme.current,
                LocalSystemReduceMotion.current,
                LocalAppearance.current,
                LocalAppVersion.current
            )

            cursor = LocalResizePointerIcon.current
            fileDrop = LocalFileDrop.current(FileDropHandlers({}))
        }

        assertEquals(
            listOf(true, true, appearance, "1.0.0"),
            seen
        )

        assertNotEquals(PointerIcon.Hand, cursor)

        assertNotEquals(Modifier, fileDrop)
    }

    private fun render(content: @Composable () -> Unit) {
        UiThread.run {
            ImageComposeScene(width = SIZE, height = SIZE) {
                NotekeaAppLocals(
                    environment,
                    Appearance(),
                    AppPreferences(),
                    content
                )
            }.use { scene ->
                SceneClock(3).settle(scene)
            }
        }
    }

    private companion object {
        const val SIZE = 100
    }
}
