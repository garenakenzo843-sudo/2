package com.kenken.kenfps

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** ประวัติทุกครั้งที่กด "เสร็จสิ้น": ไฟล์ไหนถูกแก้บ้าง และยัง "บันทึก" ไปที่เครื่องหรือยัง
 *  ยังไม่มีไฟล์เข้ารหัสจริงแนบ (รอเฟสเข้ารหัส) แต่เก็บรายการค่าที่แก้ไว้ครบ บันทึกซ้ำย้อนหลังได้เสมอ */
data class HistoryEntry(
    val id: String, val createdAt: Long, val files: List<String>,
    val changedCount: Int, val values: Map<String, String> // pointId -> ข้อความใหม่
)

object HistoryStore {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("history", Context.MODE_PRIVATE)

    fun list(c: Context): List<HistoryEntry> = try {
        val arr = JSONArray(prefs(c).getString("items", "[]") ?: "[]")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val filesArr = o.getJSONArray("files")
            val files = (0 until filesArr.length()).map { filesArr.getString(it) }
            val valuesObj = o.getJSONObject("values")
            val values = valuesObj.keys().asSequence().associateWith { valuesObj.getString(it) }
            HistoryEntry(o.getString("id"), o.getLong("createdAt"), files, o.getInt("changedCount"), values)
        }.sortedByDescending { it.createdAt }
    } catch (e: Exception) { emptyList() }

    fun add(c: Context, files: List<String>, values: Map<String, String>): HistoryEntry {
        val entry = HistoryEntry(UUID.randomUUID().toString().take(8), System.currentTimeMillis(), files, values.size, values)
        val arr = JSONArray(prefs(c).getString("items", "[]") ?: "[]")
        val o = JSONObject()
            .put("id", entry.id).put("createdAt", entry.createdAt)
            .put("files", JSONArray(files)).put("changedCount", entry.changedCount)
            .put("values", JSONObject(values as Map<*, *>))
        arr.put(o)
        prefs(c).edit().putString("items", arr.toString()).apply()
        return entry
    }
}
