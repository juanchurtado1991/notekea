package app.notekea.clips.data.browser

import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * A Windows pipe between Notekea and a program it starts, for more than the three Java gives: one of its ends is the
 * program's ([isToProgram]: the one read from), which it inherits and is told by its [number]; the other is Notekea's.
 */
internal class WindowsPipe(isToProgram: Boolean) : AutoCloseable {
    private val given: Pointer
    private val own: Pointer
    private val isGiven = AtomicBoolean()

    // Read and changed under this pipe's lock, as Windows gives the number of a closed one to the next file opened.
    private var isClosed = false

    init {
        val reading = PointerByReference()
        val writing = PointerByReference()
        WindowsKernel.ask("CreatePipe", reading, writing, null, BUFFER_BYTES)
        given = (if (isToProgram) reading else writing).value
        own = (if (isToProgram) writing else reading).value
        WindowsKernel.ask("SetHandleInformation", given, INHERITED, INHERITED)
    }

    val number: Long get() = Pointer.nativeValue(given)

    /** Lets go of the program's end once it has it, so that the pipe ends when the program does. */
    fun give() {
        if (!isGiven.getAndSet(true)) WindowsKernel.close(given)
    }

    /** What is written goes to the program. */
    fun output(): OutputStream = object : OutputStream() {
        override fun write(byte: Int) = write(byteArrayOf(byte.toByte()))

        override fun write(bytes: ByteArray, offset: Int, length: Int) = synchronized(this@WindowsPipe) {
            if (isClosed) throw IOException("The pipe is closed")
            var start = offset
            val written = IntByReference()

            while (start < offset + length) {
                val part = bytes.copyOfRange(start, offset + length)
                WindowsKernel.ask("WriteFile", own, part, part.size, written, null)
                start += written.value
            }
        }

        override fun close() = this@WindowsPipe.close()
    }

    /** What the program writes, until it ends. */
    fun input(): InputStream = object : InputStream() {
        override fun read(): Int {
            val byte = ByteArray(1)
            return if (read(byte) < 0) -1 else byte.first().toUByte().toInt()
        }

        // A pipe whose other end is gone fails to read: that is its end.
        override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
            val part = ByteArray(length)
            val read = IntByReference()
            if (!WindowsKernel.isDone("ReadFile", own, part, length, read, null)) return -1
            part.copyInto(bytes, offset, 0, read.value)
            return read.value
        }

        override fun close() = this@WindowsPipe.close()
    }

    /** Closes both ends; one being written is closed once that ends. */
    @Synchronized
    override fun close() {
        give()
        if (!isClosed) WindowsKernel.close(own)
        isClosed = true
    }

    private companion object {
        const val BUFFER_BYTES = 1 shl 16
        const val INHERITED = 1
    }
}
