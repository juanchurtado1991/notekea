package app.notekea.chat.eval

import app.notekea.charts.data.GhostChartCodec
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.notes.data.NioNoteFileAttributes
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.shell.data.chat.ChartsForChat
import okio.FileSystem

/** The charts a probe's chat draws, on the real disk as the app draws them. */
internal fun probeCharts(
    fileSystem: FileSystem,
    dispatchers: JvmAppDispatchers
): ChartsForChat = ChartsForChat(
    codec = GhostChartCodec(),
    contentStore = OkioNoteContentStore(fileSystem, dispatchers, NioNoteFileAttributes()),
    files = OkioNoteFileOperations(fileSystem = fileSystem, dispatchers = dispatchers)
)
