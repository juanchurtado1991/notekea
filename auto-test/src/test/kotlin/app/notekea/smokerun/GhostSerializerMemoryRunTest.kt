package app.notekea.smokerun

import androidx.compose.ui.test.ExperimentalTestApi
import java.io.File
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class GhostSerializerMemoryRunTest {
    @Test
    fun `memory of the Ghost Serializer vault comes back after its notes and the vault close`() =
        smokeRun(RUN, listOf(VAULT)) { app ->
            openVault(
                app,
                VAULT,
                FIRST_MODULE,
                OPEN_MILLIS
            )

            measureVault(
                app,
                RUN,
                VAULT,
                NOTES.map {
                    it to firstLineOf(it)
                },
                SEARCH,
                OPEN_MILLIS,
                null
            )
        }

    private fun firstLineOf(note: String): String = File(VAULT_FOLDER)
        .walkTopDown()
        .first { it.name == "$note.md" }
        .readLines()
        .dropWhile {
            !it.startsWith(TITLE)
        }.drop(n = 1)
        .first { it.isNotBlank() }

    companion object {
        private const val FIRST_MODULE = "ghost-api"
        private const val OPEN_MILLIS = 120_000L
        private const val RUN = "ghost-serializer"
        private const val TITLE = "# "
        private const val VAULT = "Ghost Serializer"
        private const val VAULT_FOLDER = "../smoke-data/vaults/$VAULT"
        private val SEARCH = "perfect hash" to "PerfectHashFinder"

        private val NOTES = listOf(
            "Ghost",
            "GhostJsonFlatReader",
            "GhostJsonStringReader",
            "GhostJsonReader",
            "GhostJsonWriter",
            "GhostJsonStringWriter",
            "FlatByteArrayWriter",
            "GhostDoubleFormatter",
            "PerfectHashFinder",
            "DeserializeCodeEmitter",
            "SerializerImportResolver",
            "BaseDeserializeEmitter",
            "GhostYamlCursorTraversal",
            "GhostEiselLemirePowers",
            "GhostJsonFloatParseHelpers",
            "GhostJsonValueCaptureScan",
            "GhostHttpMessageConverter",
            "ProtoTimestampCodec",
            "ListSerializer",
            "GhostSerializerLookup"
        )
    }
}
