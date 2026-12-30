package app.notekea.feature.clips.data.browser

import app.notekea.core.platform.data.WindowsKernel
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicBoolean

internal class WindowsPipe(isToProgram: Boolean) : AutoCloseable {
    private val given: Pointer
    private val own: Pointer
    private val isGiven = AtomicBoolean()

    // Guarded by the pipe's lock: Windows reuses a closed handle's number for the next file.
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

    fun give() {
        if (!isGiven.getAndSet(true)) WindowsKernel.close(given)
    }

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
