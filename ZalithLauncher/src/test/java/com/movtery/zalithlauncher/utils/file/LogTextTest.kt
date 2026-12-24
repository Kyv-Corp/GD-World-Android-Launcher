package com.movtery.zalithlauncher.utils.file

import java.io.RandomAccessFile
import java.io.Reader
import java.io.StringReader
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LogTextTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun previewDoesNotReadTheRestOfAnUnboundedLog() {
        var consumed = 0
        val source = object : Reader() {
            override fun read(buffer: CharArray, offset: Int, length: Int): Int {
                check(consumed + length <= 2000) { "Preview read beyond its limit" }
                buffer.fill('x', offset, offset + length)
                consumed += length
                return length
            }
            override fun close() = Unit
        }
        assertEquals("x".repeat(2000), source.readTextAtMost(2000))
        assertEquals(2000, consumed)
    }

    @Test fun previewHandlesShortReads() {
        val source = object : StringReader("abcdef") {
            override fun read(buffer: CharArray, offset: Int, length: Int) =
                super.read(buffer, offset, minOf(length, 2))
        }
        assertEquals("abcde", source.readTextAtMost(5))
    }

    @Test fun emptyAndZeroLengthPreviewsAreEmpty() {
        assertEquals("", StringReader("").readTextAtMost(10))
        assertEquals("", StringReader("unchanged").readTextAtMost(0))
        assertThrows(IllegalArgumentException::class.java) { StringReader("").readTextAtMost(-1) }
    }

    @Test fun smallUtf8LogIsReturnedIntact() {
        val file = folder.newFile().apply { writeText("Журнал\n世界\n") }
        assertEquals(LogPreview("Журнал\n世界\n", false), file.readLogTail())
    }

    @Test fun largeSparseLogKeepsTheFinalErrorAndDoesNotModifyTheFile() {
        val file = folder.newFile()
        val ending = "\nfatal: final error\n".toByteArray()
        RandomAccessFile(file, "rw").use {
            it.setLength(32L * 1024 * 1024)
            it.seek(it.length() - ending.size)
            it.write(ending)
        }
        val preview = file.readLogTail(128)
        assertTrue(preview.truncated)
        assertTrue(preview.text.endsWith(ending.toString(Charsets.UTF_8)))
        assertTrue(preview.text.length <= 128)
        assertEquals(32L * 1024 * 1024, file.length())
        RandomAccessFile(file, "r").use {
            it.seek(it.length() - ending.size)
            val actual = ByteArray(ending.size)
            it.readFully(actual)
            assertArrayEquals(ending, actual)
        }
    }

    @Test fun tailHandlesEmptyLogAndRejectsInvalidLimits() {
        val file = folder.newFile()
        assertEquals(LogPreview("", false), file.readLogTail())
        assertThrows(IllegalArgumentException::class.java) { file.readLogTail(0) }
    }
}
