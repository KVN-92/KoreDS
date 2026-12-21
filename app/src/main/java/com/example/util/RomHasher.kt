package com.example.util

import com.example.model.ConsoleCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipFile

data class RomHashResult(
    val md5Hex: String,
    val methodNote: String
)

/**
 * Header-aware streaming ROM MD5 hasher compatible with RetroAchievements (`rcheevos`)
 * cartridge rules:
 * - Unpacks the first playable ROM entry inside `.zip` archives automatically
 * - Strips 16-byte `NES\x1A` iNES headers for NES
 * - Strips 512-byte SMC/SWC copier headers for SNES when `length % 1024 == 512`
 * - Normalizes `.v64` (byte-swapped) and `.n64` (little-endian) N64 ROMs to big-endian `.z64`
 * - Caps stream reads at 64 MB so multi-GB optical disc images never stall microSD I/O
 */
object RomHasher {

    private const val MAX_HASHABLE_BYTES: Long = 64L * 1024L * 1024L

    suspend fun computeRaMd5(
        filePath: String,
        consoleSlug: String
    ): RomHashResult? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.isFile || !file.canRead()) return@withContext null
        val ext = file.extension.lowercase()

        if (ext == "zip") {
            return@withContext hashFirstZipEntry(file, consoleSlug)
        }
        if (file.length() <= 0L || file.length() > MAX_HASHABLE_BYTES) {
            return@withContext null
        }

        runCatching {
            file.inputStream().buffered().use { stream ->
                hashStream(
                    input = stream,
                    totalLength = file.length(),
                    consoleSlug = consoleSlug.lowercase(),
                    extension = ext
                )
            }
        }.getOrNull()
    }

    /**
     * Pure byte-array overload for deterministic unit testing without filesystem setup.
     */
    fun computeRaMd5ForBytes(
        bytes: ByteArray,
        consoleSlug: String,
        extension: String = ""
    ): RomHashResult {
        return hashStream(
            input = ByteArrayInputStream(bytes),
            totalLength = bytes.size.toLong(),
            consoleSlug = consoleSlug.lowercase(),
            extension = extension.lowercase()
        )
    }

    private fun hashFirstZipEntry(zipFile: File, consoleSlug: String): RomHashResult? {
        return runCatching {
            ZipFile(zipFile).use { zf ->
                val entries = zf.entries()
                var scanned = 0
                while (entries.hasMoreElements() && scanned < 64) {
                    val entry = entries.nextElement()
                    scanned++
                    if (entry.isDirectory) continue
                    val name = entry.name.substringAfterLast('/')
                    if (ConsoleCatalog.isKnownBiosOrNonGameFile(name)) continue
                    val ext = name.substringAfterLast('.', "").lowercase()
                    if (ext.isBlank() || ext in setOf("txt", "nfo", "xml", "json", "md", "diz", "png", "jpg")) {
                        continue
                    }
                    if (entry.size > MAX_HASHABLE_BYTES) return@use null
                    val totalSize = entry.size.takeIf { it > 0L } ?: -1L
                    zf.getInputStream(entry).buffered().use { entryStream ->
                        val res = hashStream(
                            input = entryStream,
                            totalLength = totalSize,
                            consoleSlug = consoleSlug.lowercase(),
                            extension = ext
                        )
                        return@use res.copy(methodNote = "ZIP(${res.methodNote})")
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun hashStream(
        input: InputStream,
        totalLength: Long,
        consoleSlug: String,
        extension: String
    ): RomHashResult {
        val md = MessageDigest.getInstance("MD5")
        val buf = ByteArray(16 * 1024)

        // Check header / endianness using a small peek buffer
        val firstRead = readUpTo(input, buf, 512)
        if (firstRead <= 0) {
            return RomHashResult(bytesToHex(md.digest()), "empty")
        }

        when {
            // NES: strip 16-byte iNES header ("NES\x1A")
            (consoleSlug == "nes" || extension == "nes") &&
                firstRead >= 16 &&
                buf[0] == 0x4E.toByte() &&
                buf[1] == 0x45.toByte() &&
                buf[2] == 0x53.toByte() &&
                buf[3] == 0x1A.toByte() -> {
                md.update(buf, 16, firstRead - 16)
                pumpRemainder(input, md, buf)
                return RomHashResult(bytesToHex(md.digest()), "NES iNES-stripped MD5")
            }

            // SNES: strip 512-byte copier header if totalLength % 1024 == 512
            (consoleSlug == "snes" || extension in setOf("smc", "sfc")) &&
                totalLength > 512L &&
                (totalLength % 1024L == 512L) &&
                firstRead == 512 -> {
                pumpRemainder(input, md, buf)
                return RomHashResult(bytesToHex(md.digest()), "SNES SMC-stripped MD5")
            }

            // N64 .v64 byte-swapped (0x37 0x80 0x40 0x12) -> pairwise swap to .z64
            (consoleSlug == "n64" || extension in setOf("v64", "n64", "z64")) &&
                firstRead >= 4 &&
                buf[0] == 0x37.toByte() &&
                buf[1] == 0x80.toByte() &&
                buf[2] == 0x40.toByte() &&
                buf[3] == 0x12.toByte() -> {
                swapPairsInPlace(buf, firstRead)
                md.update(buf, 0, firstRead)
                pumpSwappedPairs(input, md, buf)
                return RomHashResult(bytesToHex(md.digest()), "N64 v64->z64 MD5")
            }

            // N64 .n64 word-swapped (0x40 0x12 0x37 0x80) -> 4-byte reverse to .z64
            (consoleSlug == "n64" || extension in setOf("v64", "n64", "z64")) &&
                firstRead >= 4 &&
                buf[0] == 0x40.toByte() &&
                buf[1] == 0x12.toByte() &&
                buf[2] == 0x37.toByte() &&
                buf[3] == 0x80.toByte() -> {
                swapQuadsInPlace(buf, firstRead)
                md.update(buf, 0, firstRead)
                pumpSwappedQuads(input, md, buf)
                return RomHashResult(bytesToHex(md.digest()), "N64 n64->z64 MD5")
            }

            else -> {
                md.update(buf, 0, firstRead)
                pumpRemainder(input, md, buf)
                return RomHashResult(bytesToHex(md.digest()), "Raw MD5")
            }
        }
    }

    private fun readUpTo(input: InputStream, target: ByteArray, maxBytes: Int): Int {
        var offset = 0
        while (offset < maxBytes) {
            val read = input.read(target, offset, maxBytes - offset)
            if (read <= 0) break
            offset += read
        }
        return offset
    }

    private fun pumpRemainder(input: InputStream, md: MessageDigest, buf: ByteArray) {
        var total = 0L
        while (total < MAX_HASHABLE_BYTES) {
            val n = input.read(buf)
            if (n <= 0) break
            md.update(buf, 0, n)
            total += n
        }
    }

    private fun swapPairsInPlace(buf: ByteArray, length: Int) {
        var i = 0
        while (i + 1 < length) {
            val tmp = buf[i]
            buf[i] = buf[i + 1]
            buf[i + 1] = tmp
            i += 2
        }
    }

    private fun pumpSwappedPairs(input: InputStream, md: MessageDigest, buf: ByteArray) {
        var carry: Byte? = null
        var total = 0L
        while (total < MAX_HASHABLE_BYTES) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            var start = 0
            if (carry != null) {
                val pair = byteArrayOf(buf[0], carry)
                md.update(pair, 0, 2)
                carry = null
                start = 1
            }
            val remaining = n - start
            val evenLen = remaining - (remaining % 2)
            if (evenLen > 0) {
                var i = start
                while (i + 1 < start + evenLen) {
                    val tmp = buf[i]
                    buf[i] = buf[i + 1]
                    buf[i + 1] = tmp
                    i += 2
                }
                md.update(buf, start, evenLen)
            }
            if (remaining % 2 == 1) {
                carry = buf[n - 1]
            }
        }
        if (carry != null) {
            md.update(byteArrayOf(carry), 0, 1)
        }
    }

    private fun swapQuadsInPlace(buf: ByteArray, length: Int) {
        var i = 0
        while (i + 3 < length) {
            val b0 = buf[i]
            val b1 = buf[i + 1]
            val b2 = buf[i + 2]
            val b3 = buf[i + 3]
            buf[i] = b3
            buf[i + 1] = b2
            buf[i + 2] = b1
            buf[i + 3] = b0
            i += 4
        }
    }

    private fun pumpSwappedQuads(input: InputStream, md: MessageDigest, buf: ByteArray) {
        val remBuf = ByteArray(4)
        var remLen = 0
        var total = 0L
        while (total < MAX_HASHABLE_BYTES) {
            val n = input.read(buf, remLen, buf.size - remLen)
            if (n <= 0) break
            total += n
            val combined = remLen + n
            if (remLen > 0) {
                System.arraycopy(remBuf, 0, buf, 0, remLen)
            }
            val quadLen = combined - (combined % 4)
            if (quadLen > 0) {
                swapQuadsInPlace(buf, quadLen)
                md.update(buf, 0, quadLen)
            }
            remLen = combined - quadLen
            if (remLen > 0) {
                System.arraycopy(buf, quadLen, remBuf, 0, remLen)
            }
        }
        if (remLen > 0) {
            md.update(remBuf, 0, remLen)
        }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val hex = CharArray(bytes.size * 2)
        val digits = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            hex[i * 2] = digits[v ushr 4]
            hex[i * 2 + 1] = digits[v and 0x0F]
        }
        return String(hex)
    }
}
