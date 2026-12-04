package com.kenken.kenfps

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

/** ดึง points.json จาก GitHub (ไฟล์สาธารณะ ไม่ต้องใช้ token) แคชไว้ในเครื่องผู้ใช้ */
object RemotePointsRepo {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("remote_points", Context.MODE_PRIVATE)

    fun cached(c: Context): List<Point> = PointsStore.fromJson(prefs(c).getString("json", "") ?: "")
    fun lastFetchedAt(c: Context): Long = prefs(c).getLong("ts", 0L)

    /** เรียกจากเธรดเบื้องหลัง onResult ถูกเรียกบนเธรดที่เรียก refresh (ผู้เรียกต้อง runOnUiThread เอง) */
    fun refresh(c: Context, onResult: (ok: Boolean, points: List<Point>) -> Unit) {
        Thread {
            try {
                // กัน CDN แคชของ raw.githubusercontent.com ค้างนานเกินไป
                val url = PublicConfig.rawUrl() + "?t=" + (System.currentTimeMillis() / 60000)
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 12000; conn.readTimeout = 12000
                val code = conn.responseCode
                if (code in 200..299) {
                    val text = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                    val points = PointsStore.fromJson(text)
                    prefs(c).edit().putString("json", text).putLong("ts", System.currentTimeMillis()).apply()
                    onResult(true, points)
                } else onResult(false, cached(c))
            } catch (e: Exception) { onResult(false, cached(c)) }
        }.start()
    }
}
