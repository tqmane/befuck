package dev.tqmane.befuck.symbols

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.ZipFile

data class PairIpStringPool(
    val owner: String,
    val fieldArrayOffset: Int,
    val valueArrayOffset: Int,
)

/** Reads the host APK's own PairIP startup program to restore its lifecycle DEX and string pools. */
data class HostPairIpProgram(
    val assetEntry: String,
    val assetSha256: String,
    val dexOffset: Int,
    val dexLength: Int,
    val dexSha256: String,
    val stringPools: List<PairIpStringPool>,
) {
    fun readFromApk(apkPath: String): ByteArray {
        val data = ZipFile(apkPath).use { zipFile ->
            val entry = zipFile.getEntry(assetEntry) ?: throw IOException("Missing $assetEntry in $apkPath")
            if (entry.size !in 1L..MAX_PROGRAM_BYTES) {
                throw IOException("Unexpected PairIP program size: ${entry.size}")
            }
            zipFile.getInputStream(entry).use { input ->
                val output = ByteArrayOutputStream(entry.size.toInt())
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
        }
        val digest = sha256Hex(data)
        check(digest == assetSha256) {
            "Host PairIP program digest mismatch: expected=$assetSha256 actual=$digest"
        }
        return data
    }

    fun extractDex(data: ByteArray): ByteArray {
        require(dexOffset >= 0 && dexLength >= MIN_DEX_LENGTH && dexOffset + dexLength <= data.size) {
            "PairIP DEX slice out of bounds: offset=$dexOffset length=$dexLength total=${data.size}"
        }
        val dex = data.copyOfRange(dexOffset, dexOffset + dexLength)
        for (i in DEX_MAGIC.indices) {
            require(dex[i] == DEX_MAGIC[i]) { "Unexpected PairIP DEX magic at byte $i" }
        }
        val digest = sha256Hex(dex)
        check(digest == dexSha256) {
            "Host PairIP DEX digest mismatch: expected=$dexSha256 actual=$digest"
        }
        return dex
    }

    fun decodeStringPools(data: ByteArray): Map<String, Map<String, String>> = buildMap {
        for (pool in stringPools) {
            val names = decodeArray(data, pool.fieldArrayOffset)
            val values = decodeArray(data, pool.valueArrayOffset)
            require(names.size == values.size) {
                "PairIP pool size mismatch for ${pool.owner}: names=${names.size} values=${values.size}"
            }
            put(pool.owner, names.zip(values).toMap())
        }
    }

    private fun u16(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or ((data[offset + 1].toInt() and 0xFF) shl 8)

    private fun u32(data: ByteArray, offset: Int): Long =
        (data[offset].toLong() and 0xFFL) or
            ((data[offset + 1].toLong() and 0xFFL) shl 8) or
            ((data[offset + 2].toLong() and 0xFFL) shl 16) or
            ((data[offset + 3].toLong() and 0xFFL) shl 24)

    private fun address(data: ByteArray, offset: Int): Int {
        require(offset >= 0 && offset + 4 <= data.size) { "PairIP address out of bounds: $offset" }
        val length = data.size.toLong()
        val mask = length.inv() and 0xFFFFFFFFL
        return ((u32(data, offset) xor mask) % length).toInt()
    }

    private fun decodeString(data: ByteArray, offset: Int): String {
        val record = address(data, offset)
        val encrypted = address(data, record)
        val key = address(data, record + 4)
        require(encrypted + 2 <= data.size && key + 2 <= data.size) { "PairIP string header out of bounds" }
        val size = u16(data, encrypted) xor u16(data, key)
        require(encrypted + size + 2 <= data.size && key + minOf(size + 2, 256) <= data.size) {
            "PairIP string payload out of bounds: size=$size"
        }
        val raw = ByteArray(size)
        for (i in 0 until size) {
            raw[i] = (data[encrypted + i + 2].toInt() xor data[key + ((i + 2) and 0xFF)].toInt()).toByte()
        }
        return decodeMutf8(raw)
    }

    private fun decodeMutf8(raw: ByteArray): String {
        if (raw.size <= 0xFFFF) {
            val framed = ByteArray(raw.size + 2)
            framed[0] = (raw.size ushr 8).toByte()
            framed[1] = (raw.size and 0xFF).toByte()
            System.arraycopy(raw, 0, framed, 2, raw.size)
            return DataInputStream(ByteArrayInputStream(framed)).readUTF()
        }
        return String(raw, StandardCharsets.UTF_8)
    }

    private fun decodeArray(data: ByteArray, offset: Int): List<String> {
        require(offset >= 0 && offset + 2 <= data.size) { "PairIP array out of bounds: $offset" }
        val count = (u16(data, offset) xor offset).inv() and 0xFFFF
        require(count in 1..100 && offset + 2 + count * 4 <= data.size) {
            "Unexpected PairIP array count=$count at offset=$offset"
        }
        return List(count) { i ->
            decodeString(data, address(data, offset + 2 + i * 4))
        }
    }

    companion object {
        private const val MAX_PROGRAM_BYTES = 4L * 1024L * 1024L
        private const val MIN_DEX_LENGTH = 112
        private val DEX_MAGIC = byteArrayOf(0x64, 0x65, 0x78, 0x0A, 0x30, 0x33, 0x35, 0x00)

        private fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
