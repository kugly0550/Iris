package party.qwer.iris

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HardwarePreferencesTest {
    private fun field(tag: Int, bytes: ByteArray): ByteArray =
        byteArrayOf(tag.toByte(), bytes.size.toByte()) + bytes

    private fun entry(key: String, value: ByteArray): ByteArray =
        field(10, field(10, key.toByteArray()) + field(18, value))

    @Test fun readsStringsAndSkipsOtherPreferenceTypes() {
        val bytes = entry("NotificationReferer", field(42, "new-reference".toByteArray())) +
            entry("enabled", byteArrayOf(8, 1)) +
            entry("counter", byteArrayOf(32, -106, 1)) +
            entry("ratio", byteArrayOf(21, 0, 0, 0, 0)) +
            entry("double", byteArrayOf(57, 0, 0, 0, 0, 0, 0, 0, 0)) +
            entry("d_id", field(42, "device-id".toByteArray()))
        assertEquals(mapOf("NotificationReferer" to "new-reference", "d_id" to "device-id"),
            HardwarePreferences.stringPreferences(bytes))
    }

    @Test fun rejectsTruncatedOrOverflowingInput() {
        for (bytes in listOf(byteArrayOf(10, 50, 1), byteArrayOf(-128),
            byteArrayOf(10, -1, -1, -1, -1, 15), ByteArray(11) { -1 })) {
            assertThrows(IllegalArgumentException::class.java) {
                HardwarePreferences.stringPreferences(bytes)
            }
        }
    }

    @Test fun skipsUnknownFields() {
        assertEquals(emptyMap<String, String>(), HardwarePreferences.stringPreferences(byteArrayOf(16, 1)))
    }
}
