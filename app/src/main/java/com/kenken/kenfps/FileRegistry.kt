package com.kenken.kenfps

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** รายชื่อไฟล์ภาษาที่แอดมินเพิ่มไว้ (ชื่อที่ตั้งเอง + uri ที่ขอสิทธิ์อ่านถาวรแล้ว + sha ของไฟล์ต้นฉบับบน GitHub ถ้าเคยอัปโหลด) */
object FileRegistry {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("file_registry", Context.MODE_PRIVATE)

    data class Entry(val name: String, val uri: String, val sourceSha: String? = null)

    fun list(c: Context): List<Entry> = try {
        val arr = JSONArray(prefs(c).getString("files", "[]") ?: "[]")
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Entry(o.getString("name"), o.getString("uri"), o.optString("sourceSha", null.toString()).let { s -> if (s == "null") null else s })
        }
    } catch (e: Exception) { emptyList() }

    fun add(c: Context, name: String, uri: String) {
        val old = list(c).find { it.name == name }
        val l = list(c).filterNot { it.name == name }.toMutableList()
        l.add(Entry(name, uri, old?.sourceSha))
        save(c, l)
    }

    fun setSourceSha(c: Context, name: String, sha: String?) {
        val l = list(c).map { if (it.name == name) it.copy(sourceSha = sha) else it }
        save(c, l)
    }

    fun remove(c: Context, name: String) { save(c, list(c).filterNot { it.name == name }) }

    private fun save(c: Context, l: List<Entry>) {
        val arr = JSONArray()
        for (e in l) {
            val o = JSONObject().put("name", e.name).put("uri", e.uri)
            if (e.sourceSha != null) o.put("sourceSha", e.sourceSha)
            arr.put(o)
        }
        prefs(c).edit().putString("files", arr.toString()).apply()
    }
}
