package com.testbuddy.app

import java.io.FileOutputStream
import java.io.OutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path

internal object OutputCapture {
    fun start(file: Path) {
        Files.createDirectories(file.parent)
        val copy = FileOutputStream(file.toFile(), true)

        System.setOut(PrintStream(Both(System.out, copy), true))

        System.setErr(PrintStream(Both(System.err, copy), true))
    }

    private class Both(private val first: OutputStream, private val second: OutputStream) : OutputStream() {
        override fun write(byte: Int) {
            first.write(byte)
            second.write(byte)
        }

        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            first.write(bytes, offset, length)
            second.write(bytes, offset, length)
        }

        override fun flush() {
            first.flush()
            second.flush()
        }
    }
}
