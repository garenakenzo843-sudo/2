package com.kenken.kenfps

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** รายชื่อไฟล์ภาษาที่แอดมินเพิ่มไว้ (ชื่อที่ตั้งเอง + uri ที่ขอสิทธิ์อ่านถาวรแล้ว) */
object FileRegistry {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("file_registry", Context.MODE_PRIVATE)

    data class Entry(val name: String, val uri: String)

    fun list(c: Context): List<Entry> = try {
        val arr = JSONArray(prefs(c).getString("files", "[]") ?: "[]")
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Entry(o.getString("name"), o.getString("uri"))
        }
    } catch (e: Exception) { emptyList() }

    fun add(c: Context, name: String, uri: String) {
        val l = list(c).filterNot { it.name == name }.toMutableList()
        l.add(Entry(name, uri))
        save(c, l)
    }

    fun remove(c: Context, name: String) { save(c, list(c).filterNot { it.name == name }) }

    private fun save(c: Context, l: List<Entry>) {
        val arr = JSONArray()
        for (e in l) arr.put(JSONObject().put("name", e.name).put("uri", e.uri))
        prefs(c).edit().putString("files", arr.toString()).apply()
    }
}
