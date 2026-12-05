package com.kenken.kenfps

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** จุดแก้ไข 1 จุด: ผูกกับไฟล์+รหัสบรรทัดเดิม พร้อมชื่อที่แอดมินตั้งให้คนทั่วไปอ่านง่าย */
data class Point(val id: String, val file: String, val key: String, val label: String, val original: String,
                  val category: String = "ทั่วไป")

/** เก็บรายการจุดแก้ไขไว้ในเครื่องแอดมิน (แคชจาก GitHub) + สถานะว่ามีอะไรแก้ค้างยังไม่ sync ขึ้นไหม */
object PointsStore {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("points_cache", Context.MODE_PRIVATE)

    fun toJson(points: List<Point>): String {
        val arr = JSONArray()
        for (p in points) arr.put(JSONObject()
            .put("id", p.id).put("file", p.file).put("key", p.key)
            .put("label", p.label).put("original", p.original).put("category", p.category))
        return JSONObject().put("points", arr).toString()
    }

    fun fromJson(text: String): List<Point> = try {
        val arr = JSONObject(text).getJSONArray("points")
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Point(o.getString("id"), o.getString("file"), o.getString("key"),
                o.optString("label", ""), o.optString("original", ""),
                o.optString("category", "ทั่วไป").ifBlank { "ทั่วไป" })
        }
    } catch (e: Exception) { emptyList() }

    fun load(c: Context): MutableList<Point> =
        fromJson(prefs(c).getString("points", "") ?: "").toMutableList()

    fun save(c: Context, points: List<Point>, dirty: Boolean) {
        prefs(c).edit().putString("points", toJson(points)).putBoolean("dirty", dirty).apply()
    }

    fun isDirty(c: Context) = prefs(c).getBoolean("dirty", false)
    fun lastSha(c: Context): String? = prefs(c).getString("sha", null)
    fun setLastSha(c: Context, sha: String?) { prefs(c).edit().putString("sha", sha).apply() }

    fun upsert(c: Context, point: Point) {
        val list = load(c)
        val i = list.indexOfFirst { it.file == point.file && it.key == point.key }
        if (i >= 0) list[i] = point.copy(id = list[i].id) else list.add(point)
        save(c, list, dirty = true)
    }

    fun remove(c: Context, id: String) {
        val list = load(c).filterNot { it.id == id }
        save(c, list, dirty = true)
    }

    fun newId(): String = UUID.randomUUID().toString().take(8)
}
