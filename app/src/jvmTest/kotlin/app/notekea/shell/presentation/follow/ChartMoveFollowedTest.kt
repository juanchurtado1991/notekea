package app.notekea.shell.presentation.follow

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.charts.data.GhostChartCodec
import app.notekea.feature.charts.domain.Chart
import app.notekea.feature.charts.domain.ChartEdit
import app.notekea.feature.charts.domain.ChartShape
import app.notekea.feature.charts.presentation.ChartsIntent
import app.notekea.feature.charts.presentation.ChartsViewModel
import app.notekea.feature.tree.presentation.model.VaultTreeEffect
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.shell.domain.ChatVaultChange
import java.nio.file.Files
import kotlin.io.path.createDirectories
import kotlin.io.path.moveTo
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class ChartMoveFollowedTest {
    private val dispatcher = StandardTestDispatcher()
    private val app = VaultViewModels(dispatcher)
    private val vault = app.vault
    private val codec = GhostChartCodec()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() {
        app.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `the edit is saved where the tree moved the chart's folder`() = runTest(dispatcher) {
        val old = vault.resolve(FLOW.value)
        old.parent.createDirectories()
        old.writeText(codec.write(Chart.EMPTY))
        val charts = app.viewModel<ChartsViewModel>()

        charts.onIntent(ChartsIntent.OnShownChange(false, setOf(FLOW)))
        runCurrent()
        charts.onIntent(ChartsIntent.OnEdit(FLOW, ChartEdit.Add(ChartShape.DIAMOND, 0, 0)))
        old.parent.moveTo(vault.resolve(MOVED.folder.value))

        followTreeEffect(VaultTreeEffect.EntryRenamed(FLOW.folder, MOVED.folder), app.workspace(charts))
        runCurrent()
        val done = CompletableDeferred<Boolean>()
        charts.onIntent(ChartsIntent.OnFlushRequest(done))
        runCurrent()
        // The tree and the tasks go on by the clock, which would keep the test from ending.
        app.cancel()

        assertEquals(
            Triple(true, 1, false),
            Triple(
                done.await(),
                codec.read(vault.resolve(MOVED.value).readText())?.nodes?.size,
                Files.exists(old)
            )
        )
    }

    @Test
    fun `a folder the chat moved stays open in the tree at its new place`() = runTest(dispatcher) {
        vault.resolve(FLOW.value).parent.createDirectories()
        vault.resolve(FLOW.value).writeText(codec.write(Chart.EMPTY))
        val all = app.workspace()
        runCurrent()
        all.tree.onIntent(VaultTreeIntent.OnChevronClick(FLOW.folder))

        followChatVaultChange(ChatVaultChange.Moved(vault.toString(), FLOW.folder, MOVED.folder, emptyList()), all)

        runCurrent()
        val moved = all.tree.state.value.preferences.expandedFolders
        followChatVaultChange(ChatVaultChange.Trashed(vault.toString(), MOVED.folder), all)
        runCurrent()
        app.cancel()

        assertEquals(setOf(MOVED.folder) to emptySet(), moved to all.tree.state.value.preferences.expandedFolders)
    }

    private companion object {
        val FLOW = RelativePath("Flows/Orders.canvas")
        val MOVED = RelativePath("Shop/Orders.canvas")
    }
}
