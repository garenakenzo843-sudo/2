package com.kenken.kenfps

import android.content.Context

/** จำว่าใครล็อกอินอยู่ในเครื่องนี้ (เก็บแค่ชื่อผู้ใช้ ไม่เก็บรหัสผ่าน) */
object Session {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)
    fun username(c: Context): String = prefs(c).getString("user", "") ?: ""
    fun isLoggedIn(c: Context) = username(c).isNotEmpty()
    fun login(c: Context, u: String) { prefs(c).edit().putString("user", u).apply() }
    fun logout(c: Context) {
        val u = username(c)
        if (u.isNotEmpty()) AuthRepo.setOnline(u, false)
        prefs(c).edit().remove("user").apply()
    }
}
