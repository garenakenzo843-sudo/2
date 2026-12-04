package com.kenken.kenfps

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** ประวัติทุกครั้งที่กด "เสร็จสิ้น": ไฟล์ไหนถูกแก้บ้าง พร้อมไบต์ที่เข้ารหัสแล้วจริง (บันทึกซ้ำย้อนหลังได้เสมอ) */
data class HistoryEntry(
    val id: String, val createdAt: Long,
    val values: Map<String, String>,      // pointId -> ข้อความใหม่ (ไว้แสดงผลให้ดู)
    val fileBytesBase64: Map<String, String> // ชื่อไฟล์เดิม -> เนื้อหาที่เข้ารหัสแล้ว (base64)
) {
    val files: List<String> get() = fileBytesBase64.keys.toList()
    val changedCount: Int get() = values.size
}

object HistoryStore {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("history", Context.MODE_PRIVATE)

    fun list(c: Context): List<HistoryEntry> = try {
        val arr = JSONArray(prefs(c).getString("items", "[]") ?: "[]")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val valuesObj = o.getJSONObject("values")
            val values = valuesObj.keys().asSequence().associateWith { valuesObj.getString(it) }
            val filesObj = o.optJSONObject("files") ?: JSONObject()
            val files = filesObj.keys().asSequence().associateWith { filesObj.getString(it) }
            HistoryEntry(o.getString("id"), o.getLong("createdAt"), values, files)
        }.sortedByDescending { it.createdAt }
    } catch (e: Exception) { emptyList() }

    fun add(c: Context, values: Map<String, String>, fileBytes: Map<String, ByteArray>): HistoryEntry {
        val filesB64 = fileBytes.mapValues { Base64.encodeToString(it.value, Base64.NO_WRAP) }
        val entry = HistoryEntry(UUID.randomUUID().toString().take(8), System.currentTimeMillis(), values, filesB64)
        val arr = JSONArray(prefs(c).getString("items", "[]") ?: "[]")
        val filesJson = JSONObject(); for ((k, v) in filesB64) filesJson.put(k, v)
        val valuesJson = JSONObject(); for ((k, v) in values) valuesJson.put(k, v)
        val o = JSONObject().put("id", entry.id).put("createdAt", entry.createdAt)
            .put("values", valuesJson).put("files", filesJson)
        arr.put(o)
        prefs(c).edit().putString("items", arr.toString()).apply()
        return entry
    }

    fun fileBytes(entry: HistoryEntry): Map<String, ByteArray> =
        entry.fileBytesBase64.mapValues { Base64.decode(it.value, Base64.NO_WRAP) }
}
