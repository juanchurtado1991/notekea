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
            expected = listOf<Int?>(48, null),
            actual = listOf(GgufLayers.of(path = gguf.path), GgufLayers.of(path = other.path))
        )
    }

    // A GGUF header with a name, an array of numbers, then the block count, as llama.cpp writes them.
    private fun header(): ByteArray = ByteArrayOutputStream().apply {
        int(value = 0x46554747)
        int(value = 3)
        long(value = 0)
        long(value = 3)
        text(value = "general.name")
        int(value = 8)
        text(value = "Gemma 4 12B")
        text(value = "tokenizer.scores")
        int(value = 9)
        int(value = 6)
        long(value = 2)
        int(value = 0)
        int(value = 0)
        text(value = "gemma4.block_count")
        int(value = 4)
        int(value = 48)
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
        long(value = value.length.toLong())
        write(value.toByteArray())
    }
}
