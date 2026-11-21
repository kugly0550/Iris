package party.qwer.iris

import android.content.Intent
import android.net.Uri
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import party.qwer.iris.model.ReplyRequest

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [33])
class MediaCompatibilityTest {
    @Test fun legacyFileKeepsNameAndFileCategory() {
        val req = Json.decodeFromString<ReplyRequest>(
            """{"type":"file","room":"1","data":"YWJj","name":"보고서.txt"}""")
        val items = MediaPayload.parseLegacyMedia(req.data, req.name, MediaKind.FILE)
        assertEquals("보고서.txt", items.single().name)
        assertEquals(MediaKind.FILE, items.single().kind)
        assertArrayEquals("abc".toByteArray(), items.single().bytes)
        assertEquals("application/octet-stream", MediaPayload.intentType(items.single().kind))
    }

    @Test fun legacyMultipleFilesKeepOrderAndNames() {
        val req = Json.decodeFromString<ReplyRequest>(
            """{"type":"file_multiple","room":"1","data":["YQ==","Yg=="],"name":["가.pdf","나.zip"]}""")
        val items = MediaPayload.parseLegacyMedia(req.data, req.name, MediaKind.FILE)
        assertEquals(listOf("가.pdf", "나.zip"), items.map { it.name })
        assertEquals(listOf("a", "b"), items.map { String(it.bytes) })
    }

    @Test fun legacyVideoAndNewObjectBothWork() {
        val old = MediaPayload.parseLegacyMedia(Json.parseToJsonElement("\"YQ==\""), null, MediaKind.VIDEO)
        val fresh = MediaPayload.parseLegacyMedia(
            Json.parseToJsonElement("""{"name":"clip.mp4","b64":"Yg=="}"""), null, MediaKind.VIDEO)
        assertEquals(MediaKind.VIDEO, old.single().kind)
        assertEquals("clip.mp4", fresh.single().name)
    }

    @Test fun singleShareKeepsLgBypassAndRoom() {
        val item = MediaItem("a.pdf", "application/pdf", MediaKind.FILE, byteArrayOf(1))
        val uri = Uri.parse("file:///a.pdf")
        val intent = MediaPayload.buildSendIntent(listOf(item), arrayListOf(uri), 123L, false)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("com.kakao.talk", intent.`package`)
        assertTrue(intent.getBooleanExtra("com.lge.dual.fromAndroidUi", false))
        assertEquals(123L, intent.getLongExtra("key_id", 0))
        assertEquals(uri, intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
    }

    @Test fun multipleShareKeepsAllUris() {
        val item = MediaItem("a.mp4", "video/mp4", MediaKind.VIDEO, byteArrayOf(1))
        val uris = arrayListOf(Uri.parse("file:///a.mp4"), Uri.parse("file:///b.mp4"))
        val intent = MediaPayload.buildSendIntent(listOf(item, item), uris, 123L, false)
        assertEquals(Intent.ACTION_SEND_MULTIPLE, intent.action)
        assertEquals(uris, intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM))
    }

    @Test fun legacyGifKeepsGifNameAndMime() {
        val items = MediaPayload.parseLegacyMedia(Json.parseToJsonElement("\"R0lGODlh\""), null, MediaKind.VIDEO)
        assertEquals("video.gif", items.single().name)
        val intent = MediaPayload.buildSendIntent(items, arrayListOf(Uri.parse("file:///video.gif")), 1L, false)
        assertEquals("image/gif", intent.type)
    }

    @Test fun singlePhotoKeepsExistingMultipleSendFormat() {
        val item = MediaItem("a.png", "image/png", MediaKind.IMAGE, byteArrayOf(1))
        val intent = MediaPayload.buildSendIntent(listOf(item), arrayListOf(Uri.parse("file:///a.png")), 1L, false)
        assertEquals(Intent.ACTION_SEND_MULTIPLE, intent.action)
    }
}
