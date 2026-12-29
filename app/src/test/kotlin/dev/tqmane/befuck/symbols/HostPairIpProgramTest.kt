package dev.tqmane.befuck.symbols

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.MessageDigest

class HostPairIpProgramTest {
    @Test
    fun decodesSyntheticPairIpProgramAndValidatesDex() {
        val fields = listOf("empty", "ascii", "utf8", "mutf8Nul", "longWrap")
        val longString = (0 until 270).joinToString("") { ('a' + (it % 26)).toString() }
        val values = listOf("", "deqIdx\$volatile", "日本語テスト", "a\u0000b", longString)

        val dexBytes = ByteArray(128) { (it * 7).toByte() }
        val magic = byteArrayOf(0x64, 0x65, 0x78, 0x0A, 0x30, 0x33, 0x35, 0x00)
        System.arraycopy(magic, 0, dexBytes, 0, magic.size)

        val (blob, dexOffset, fieldArrayOffset, valueArrayOffset) = buildSyntheticProgram(
            dexBytes = dexBytes,
            fields = fields,
            values = values,
        )

        val program = HostPairIpProgram(
            assetEntry = "assets/test",
            assetSha256 = sha256Hex(blob),
            dexOffset = dexOffset,
            dexLength = dexBytes.size,
            dexSha256 = sha256Hex(dexBytes),
            stringPools = listOf(PairIpStringPool("com.example.Pool", fieldArrayOffset, valueArrayOffset)),
        )

        assertArrayEquals(dexBytes, program.extractDex(blob))
        val decoded = program.decodeStringPools(blob)
        assertEquals(1, decoded.size)
        val pool = requireNotNull(decoded["com.example.Pool"])
        assertEquals(fields.zip(values).toMap(), pool)

        val badDigestProgram = program.copy(dexSha256 = "0".repeat(64))
        assertThrows(IllegalStateException::class.java) {
            badDigestProgram.extractDex(blob)
        }

        val corruptedBlob = blob.copyOf().apply { this[dexOffset] = 0x00 }
        assertThrows(IllegalArgumentException::class.java) {
            program.extractDex(corruptedBlob)
        }
    }

    @Test
    fun knownMappings31020HasConsistentProtectedRuntimeDefinition() {
        val mapping = KnownMappings.find("3.102.0", 3606719L)
        assertNotNull(mapping)
        requireNotNull(mapping)
        assertTrue(mapping.requiresRuntimeRecovery)
        assertEquals(11, mapping.lifecycleBindings.size)
        val program = requireNotNull(mapping.hostPairIpProgram)
        assertEquals(32, program.stringPools.size)
        assertEquals(32, program.stringPools.map { it.owner }.toSet().size)
        assertEquals(32, program.stringPools.map { it.fieldArrayOffset }.toSet().size)
        assertEquals(32, program.stringPools.map { it.valueArrayOffset }.toSet().size)
    }

    @Test
    fun knownMappings31030HasConsistentProtectedRuntimeDefinition() {
        val mapping = KnownMappings.find("3.103.0", 3607763L)
        assertNotNull(mapping)
        requireNotNull(mapping)
        assertTrue(mapping.requiresRuntimeRecovery)
        assertEquals(11, mapping.lifecycleBindings.size)
        val program = requireNotNull(mapping.hostPairIpProgram)
        assertEquals(32, program.stringPools.size)
        assertEquals(32, program.stringPools.map { it.owner }.toSet().size)
        assertEquals(32, program.stringPools.map { it.fieldArrayOffset }.toSet().size)
        assertEquals(32, program.stringPools.map { it.valueArrayOffset }.toSet().size)
    }

    @Test
    fun knownMappings31040HasConsistentProtectedRuntimeDefinition() {
        val mapping = KnownMappings.find("3.104.0", 3609504L)
        assertNotNull(mapping)
        requireNotNull(mapping)
        assertTrue(mapping.requiresRuntimeRecovery)
        assertEquals(11, mapping.lifecycleBindings.size)
        val program = requireNotNull(mapping.hostPairIpProgram)
        assertEquals(32, program.stringPools.size)
        assertEquals(32, program.stringPools.map { it.owner }.toSet().size)
        assertEquals(32, program.stringPools.map { it.fieldArrayOffset }.toSet().size)
        assertEquals(32, program.stringPools.map { it.valueArrayOffset }.toSet().size)
    }

    @Test
    fun knownMappings31051HasConsistentProtectedRuntimeDefinition() {
        val mapping = KnownMappings.find("3.105.1", 3611068L)
        assertNotNull(mapping)
        requireNotNull(mapping)
        assertTrue(mapping.requiresRuntimeRecovery)
        assertEquals(11, mapping.lifecycleBindings.size)
        val program = requireNotNull(mapping.hostPairIpProgram)
        assertEquals(32, program.stringPools.size)
        assertEquals(32, program.stringPools.map { it.owner }.toSet().size)
        assertEquals(32, program.stringPools.map { it.fieldArrayOffset }.toSet().size)
        assertEquals(32, program.stringPools.map { it.valueArrayOffset }.toSet().size)
    }

    @Test
    fun knownMappings31060HasConsistentProtectedRuntimeDefinition() {
        val mapping = KnownMappings.find("3.106.0", 3611214L)
        assertNotNull(mapping)
        requireNotNull(mapping)
        assertTrue(mapping.requiresRuntimeRecovery)
        assertEquals(11, mapping.lifecycleBindings.size)
        val program = requireNotNull(mapping.hostPairIpProgram)
        assertEquals(32, program.stringPools.size)
        assertEquals(32, program.stringPools.map { it.owner }.toSet().size)
        assertEquals(32, program.stringPools.map { it.fieldArrayOffset }.toSet().size)
        assertEquals(32, program.stringPools.map { it.valueArrayOffset }.toSet().size)
    }

    private data class SyntheticProgram(
        val blob: ByteArray,
        val dexOffset: Int,
        val fieldArrayOffset: Int,
        val valueArrayOffset: Int,
    )

    private fun buildSyntheticProgram(
        dexBytes: ByteArray,
        fields: List<String>,
        values: List<String>,
    ): SyntheticProgram {
        val totalSize = 4096
        val data = ByteArray(totalSize)
        val mask = totalSize.toLong().inv() and 0xFFFFFFFFL

        fun writeU16(offset: Int, value: Int) {
            data[offset] = (value and 0xFF).toByte()
            data[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        }

        fun writeAddr(offset: Int, target: Int) {
            val encoded = target.toLong() xor mask
            data[offset] = (encoded and 0xFFL).toByte()
            data[offset + 1] = ((encoded ushr 8) and 0xFFL).toByte()
            data[offset + 2] = ((encoded ushr 16) and 0xFFL).toByte()
            data[offset + 3] = ((encoded ushr 24) and 0xFFL).toByte()
        }

        val keyOffset = 64
        for (i in 0 until 256) {
            data[keyOffset + i] = ((i * 37 + 19) and 0xFF).toByte()
        }

        val dexOffset = 384
        System.arraycopy(dexBytes, 0, data, dexOffset, dexBytes.size)

        var cursor = 600
        fun encodeMutf8(text: String): ByteArray {
            val out = ByteArrayOutputStream()
            DataOutputStream(out).writeUTF(text)
            val framed = out.toByteArray()
            return framed.copyOfRange(2, framed.size)
        }

        fun writeStringArray(items: List<String>): Int {
            val ptrOffsets = items.map { item ->
                val raw = encodeMutf8(item)
                val encOffset = cursor
                val keyLen = (data[keyOffset].toInt() and 0xFF) or ((data[keyOffset + 1].toInt() and 0xFF) shl 8)
                writeU16(encOffset, raw.size xor keyLen)
                for (i in raw.indices) {
                    data[encOffset + 2 + i] = (raw[i].toInt() xor data[keyOffset + ((i + 2) and 0xFF)].toInt()).toByte()
                }
                cursor += 2 + raw.size

                val recordOffset = cursor
                writeAddr(recordOffset, encOffset)
                writeAddr(recordOffset + 4, keyOffset)
                cursor += 8

                val ptrOffset = cursor
                writeAddr(ptrOffset, recordOffset)
                cursor += 4
                ptrOffset
            }

            val arrayOffset = cursor
            val countHeader = (items.size.inv() xor arrayOffset) and 0xFFFF
            writeU16(arrayOffset, countHeader)
            for (i in ptrOffsets.indices) {
                writeAddr(arrayOffset + 2 + i * 4, ptrOffsets[i])
            }
            cursor += 2 + items.size * 4
            return arrayOffset
        }

        val fieldArrayOffset = writeStringArray(fields)
        val valueArrayOffset = writeStringArray(values)
        return SyntheticProgram(data, dexOffset, fieldArrayOffset, valueArrayOffset)
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
