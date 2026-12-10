package app.notekea.ai.data

import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * How many layers a GGUF model has, from its header's `<architecture>.block_count`: the GPU takes a share of them
 * when it cannot hold the whole model. Null when the file is not one it can read, broken lengths included.
 */
internal object GgufLayers {
    private const val MAGIC = 0x46554747 // "GGUF", little endian.
    private const val BLOCK_COUNT = ".block_count"
    private const val MOST_KEYS = 4_096
    private const val MOST_TEXT_BYTES = 1 shl 20
    private const val MOST_ITEMS = 1L shl 24

    fun of(path: String): Int? = try {
        DataInputStream(File(path).inputStream().buffered()).use { reader ->
            countOf(reader = LittleEndian(reader))
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun countOf(reader: LittleEndian): Int? {
        if (reader.int() != MAGIC) return null
        reader.int() // version
        reader.long() // tensors
        val keys = reader.long().coerceAtMost(maximumValue = MOST_KEYS.toLong())

        repeat(times = keys.toInt()) {
            val key = reader.text()
            val type = reader.int()
            val isBlockCount = key.endsWith(suffix = BLOCK_COUNT) && type == UINT32
            if (isBlockCount) return reader.int()
            reader.skip(type = type)
        }

        return null
    }

    // The GGUF value types: their codes, and the bytes of the fixed ones.
    private const val UINT32 = 4
    private const val STRING = 8
    private const val ARRAY = 9
    private val ONE_BYTE = listOf(0, 1, 7)
    private val TWO_BYTES = listOf(2, 3)
    private val FOUR_BYTES = listOf(4, 5, 6)
    private val EIGHT_BYTES = listOf(10, 11, 12)
    private val FIXED = ONE_BYTE.associateWith { 1 } + TWO_BYTES.associateWith { 2 } +
        FOUR_BYTES.associateWith { 4 } + EIGHT_BYTES.associateWith { 8 }

    private class LittleEndian(private val input: DataInputStream) {
        fun int(): Int = ByteBuffer
            .wrap(bytes(n = 4))
            .order(ByteOrder.LITTLE_ENDIAN)
            .int

        fun long(): Long = ByteBuffer
            .wrap(bytes(n = 8))
            .order(ByteOrder.LITTLE_ENDIAN)
            .long

        fun text(): String {
            val length = lengthOf(most = MOST_TEXT_BYTES.toLong())
            return bytes(n = length.toInt()).decodeToString()
        }

        // A length the header writes, refused when a broken file makes it negative or too large to read.
        private fun lengthOf(most: Long): Long = long().also {
            require(it in 0..most) { "length $it" }
        }

        fun skip(type: Int) {
            when (type) {
                STRING -> {
                    input.skipNBytes(long())
                }

                ARRAY -> {
                    val itemType = int()
                    repeat(times = long().toInt()) { skip(type = itemType) }
                }

                else -> {
                    input.skipNBytes((FIXED[type] ?: throw IOException("type $type")).toLong())
                }
            }
        }

        private fun bytes(n: Int): ByteArray = ByteArray(size = n).also { input.readFully(it) }
    }
}
