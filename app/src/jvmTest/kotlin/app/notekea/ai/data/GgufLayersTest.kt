package app.notekea.ai.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.Test
import kotlin.test.assertEquals

/** A model's layers read from its GGUF header, past the keys before it; a file of another kind has none. */
class GgufLayersTest {
    @Test
    fun `the block count is read past the keys before it, and a file not GGUF has none`() {
        val gguf = File.createTempFile("model", ".gguf").apply {
            deleteOnExit()
            writeBytes(header())
        }

        val other = File.createTempFile("other", ".gguf").apply {
            deleteOnExit()
            writeText("not a model")
        }

        assertEquals(
            listOf<Int?>(48, null),
            listOf(GgufLayers.of(gguf.path), GgufLayers.of(other.path))
        )
    }

    // A GGUF header with a name, an array of numbers, then the block count, as llama.cpp writes them.
    private fun header(): ByteArray = ByteArrayOutputStream()
        .apply {
            int(0x46554747)
            int(3)
            long(0)
            long(3)
            text("general.name")
            int(8)
            text("Gemma 4 12B")
            text("tokenizer.scores")
            int(9)
            int(6)
            long(2)
            int(0)
            int(0)
            text("gemma4.block_count")
            int(4)
            int(48)
        }.toByteArray()

    private fun ByteArrayOutputStream.int(value: Int) {
        write(
            ByteBuffer
                .allocate(4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putInt(value)
                .array()
        )
    }

    private fun ByteArrayOutputStream.long(value: Long) {
        write(
            ByteBuffer
                .allocate(8)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putLong(value)
                .array()
        )
    }

    private fun ByteArrayOutputStream.text(value: String) {
        long(value.length.toLong())
        write(value.toByteArray())
    }
}
