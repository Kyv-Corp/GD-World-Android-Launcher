package com.movtery.zalithlauncher.utils.file

import java.io.File
import java.io.RandomAccessFile
import java.io.Reader

internal fun Reader.readTextAtMost(maxChars: Int): String {
    require(maxChars >= 0)
    val buffer = CharArray(minOf(maxChars, 8192))
    return buildString(minOf(maxChars, 8192)) {
        while (length < maxChars) {
            val count = this@readTextAtMost.read(buffer, 0, minOf(buffer.size, maxChars - length))
            if (count <= 0) break
            append(buffer, 0, count)
        }
    }
}

internal data class LogPreview(val text: String, val truncated: Boolean)

// Keep display/analysis memory bounded while retaining the final failure and the original file.
internal fun File.readLogTail(maxBytes: Int = 1024 * 1024): LogPreview {
    require(maxBytes > 0)
    return RandomAccessFile(this, "r").use { input ->
        val size = input.length()
        val offset = (size - maxBytes).coerceAtLeast(0)
        val bytes = ByteArray(minOf(size, maxBytes.toLong()).toInt())
        input.seek(offset)
        input.readFully(bytes)
        LogPreview(bytes.toString(Charsets.UTF_8), offset > 0)
    }
}
