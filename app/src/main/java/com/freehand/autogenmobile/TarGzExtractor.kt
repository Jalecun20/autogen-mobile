package com.freehand.autogenmobile

import android.util.Log
import java.io.*
import java.util.zip.GZIPInputStream

/** 极简 tar.gz 解包器：支持 regular file / symlink / directory */
class TarGzExtractor {
    fun extract(
        tarGz: InputStream, target: File,
        onProgress: ((Int) -> Unit)? = null
    ) {
        val gz = GZIPInputStream(BufferedInputStream(tarGz, 1 << 20))
        val buf = ByteArray(512)
        val data = ByteArrayOutputStream()
        var extracted = 0L
        while (true) {
            if (gz.readFully(buf, 0, 512, true) == -1) break
            val c = buf[156].toInt() and 0xFF
            if (c == 0 && !blockNonNull(buf)) break
            val name = ascii(buf, 0, 100)
            if (name.isEmpty()) continue
            val size = octal(buf, 124, 12)
            val type = (buf[156].toInt() and 0xFF).toChar()
            val mode = octal(buf, 100, 8).toInt(radix = 8)
            val linkName = if (type == '2') ascii(buf, 157, 100) else ""
            val out = File(target, name)
            when (type) {
                '0', '\u0000' -> {
                    out.parentFile?.mkdirs()
                    out.writeBytes(readFully(gz, size).also { extracted += it.size.toLong() })
                    if (mode != 0) out.setExecutable((mode and 0x100) != 0, false)
                }
                '2' -> { out.parentFile?.mkdirs(); createSymlink(linkName, out) }
                '5' -> { out.mkdirs() }
            }
            skip(gz, (size / 512 + 1) * 512 - size)
            onProgress?.invoke(extracted.coerceAtMost(1L).toInt())
        }
        gz.close()
    }

    private fun ascii(b: ByteArray, o: Int, n: Int): String {
        var end = n
        while (end > 0 && b[o + end - 1].toInt() == 0) end--
        return String(b, o, end, Charsets.ISO_8859_1)
    }
    private fun octal(b: ByteArray, o: Int, n: Int): Long {
        val s = ascii(b, o, n).trimEnd(' ')
        return if (s.isEmpty()) 0 else s.toLong(8)
    }
    private fun blockNonNull(b: ByteArray) = (0 until 512).any { b[it].toInt() != 0 }
    private fun InputStream.readFully(buf: ByteArray, off: Int, len: Int, eofOk: Boolean): Int {
        var got = 0
        while (got < len) {
            val r = read(buf, off + got, len - got)
            if (r == -1) { if (eofOk && got == 0) return -1; break }
            got += r
        }
        return got
    }
    private fun readFully(gz: InputStream, size: Long): ByteArray {
        val out = ByteArray(size.toInt())
        var off = 0
        while (off < out.size) {
            val r = gz.read(out, off, out.size - off)
            if (r == -1) break
            off += r
        }
        return out
    }
    private fun skip(gz: InputStream, n: Long) {
        var left = n
        val b = ByteArray(8192)
        while (left > 0) {
            val r = gz.read(b, 0, minOf(left.toLong(), b.size.toLong()).toInt())
            if (r == -1) break
            left -= r
        }
    }
    private fun createSymlink(target: String, link: File) {
        try {
            val r = Runtime.getRuntime().exec(arrayOf("/system/bin/ln", "-sfn", target, link.absolutePath))
            r.waitFor()
        } catch (e: Exception) { Log.w("TarGz", "symlink fail: $link") }
    }
}
