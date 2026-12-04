package com.kenken.kenfps

import android.content.Context
import org.json.JSONObject

/** ข้อความที่ผู้ใช้พิมพ์ไว้ (ยังไม่กด "เสร็จสิ้น") เก็บต่อเครื่อง ผูกกับ id ของจุดแก้ไข */
object DraftStore {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("drafts", Context.MODE_PRIVATE)

    fun get(c: Context, pointId: String): String =
        try { JSONObject(prefs(c).getString("map", "{}") ?: "{}").optString(pointId, "") } catch (e: Exception) { "" }

    fun set(c: Context, pointId: String, value: String) {
        val o = try { JSONObject(prefs(c).getString("map", "{}") ?: "{}") } catch (e: Exception) { JSONObject() }
        if (value.isEmpty()) o.remove(pointId) else o.put(pointId, value)
        prefs(c).edit().putString("map", o.toString()).apply()
    }

    fun allNonEmpty(c: Context): Map<String, String> {
        val o = try { JSONObject(prefs(c).getString("map", "{}") ?: "{}") } catch (e: Exception) { JSONObject() }
        val out = HashMap<String, String>()
        for (k in o.keys()) { val v = o.optString(k, ""); if (v.isNotEmpty()) out[k] = v }
        return out
    }

    fun clear(c: Context, ids: Collection<String>) {
        val o = try { JSONObject(prefs(c).getString("map", "{}") ?: "{}") } catch (e: Exception) { JSONObject() }
        for (id in ids) o.remove(id)
        prefs(c).edit().putString("map", o.toString()).apply()
    }
}
