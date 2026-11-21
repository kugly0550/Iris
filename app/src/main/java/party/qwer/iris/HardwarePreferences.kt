package party.qwer.iris

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** 카카오톡 26.10의 DataStore와 이전 XML 설정을 읽는다. 값은 로그에 남기지 않는다. */
object HardwarePreferences {
    fun readString(key: String): String {
        val root = File(PathUtils.getAppPath())
        val store = File(root, "files/datastore/Hardware.preferences_pb")
        if (store.exists()) {
            return stringPreferences(store.readBytes())[key]?.takeIf { it.isNotBlank() }
                ?: error("Hardware DataStore setting missing: $key")
        }
        val legacy = File(root, "shared_prefs/KakaoTalk.hw.perferences.xml")
        val factory = DocumentBuilderFactory.newInstance()
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        val entries = factory.newDocumentBuilder().parse(legacy).getElementsByTagName("string")
        for (i in 0 until entries.length) {
            val node = entries.item(i)
            if (node.attributes.getNamedItem("name")?.nodeValue == key) {
                return node.textContent.takeIf { it.isNotBlank() }
                    ?: error("Hardware XML setting is blank: $key")
            }
        }
        error("Hardware XML setting missing: $key")
    }

    // AndroidX preferences.proto: PreferenceMap(1) -> entry(key=1,value=2) -> Value.string(5).
    // https://github.com/androidx/androidx/blob/androidx-main/datastore/datastore-preferences-proto/src/main/proto/preferences.proto
    internal fun stringPreferences(bytes: ByteArray): Map<String, String> {
        val result = mutableMapOf<String, String>()
        ProtoReader(bytes).fields { field, entry ->
            if (field == 1 && entry != null) {
                var key: String? = null
                var value: String? = null
                ProtoReader(entry).fields { member, data ->
                    if (member == 1 && data != null) key = data.toString(Charsets.UTF_8)
                    if (member == 2 && data != null) {
                        ProtoReader(data).fields { kind, text ->
                            if (kind == 5 && text != null) value = text.toString(Charsets.UTF_8)
                        }
                    }
                }
                if (key != null && value != null) result[key!!] = value!!
            }
        }
        return result
    }

    private class ProtoReader(private val bytes: ByteArray) {
        private var offset = 0

        private fun varint(): Long {
            var result = 0L
            for (shift in 0..63 step 7) {
                require(offset < bytes.size) { "Truncated hardware preferences" }
                val byte = bytes[offset++].toInt() and 255
                require(shift != 63 || byte <= 1) { "Invalid preferences varint" }
                result = result or ((byte and 127).toLong() shl shift)
                if (byte and 128 == 0) return result
            }
            error("Invalid preferences varint")
        }

        private fun consume(length: Int): ByteArray {
            require(length >= 0 && length <= bytes.size - offset) { "Invalid preferences field length" }
            return bytes.copyOfRange(offset, offset + length).also { offset += length }
        }

        fun fields(visit: (Int, ByteArray?) -> Unit) {
            while (offset < bytes.size) {
                val tag = varint()
                require(tag > 0 && tag <= Int.MAX_VALUE) { "Invalid preferences field tag" }
                val data = when ((tag and 7).toInt()) {
                    0 -> { varint(); null }
                    1 -> { consume(8); null }
                    2 -> {
                        val length = varint()
                        require(length in 0..Int.MAX_VALUE.toLong()) { "Invalid preferences length" }
                        consume(length.toInt())
                    }
                    5 -> { consume(4); null }
                    else -> error("Unsupported preferences wire type")
                }
                visit((tag ushr 3).toInt(), data)
            }
        }
    }
}
