package com.kenken.kenfps

import android.content.Context

/** การตั้งค่า repo ปลายทางสำหรับ points.json (ไม่ใช่ข้อมูลลับ เก็บแบบธรรมดาได้) */
object GitHubConfig {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("gh_config", Context.MODE_PRIVATE)

    fun owner(c: Context) = prefs(c).getString("owner", "") ?: ""
    fun repo(c: Context) = prefs(c).getString("repo", "") ?: ""
    fun branch(c: Context) = prefs(c).getString("branch", "main") ?: "main"
    fun path(c: Context) = prefs(c).getString("path", "points.json") ?: "points.json"

    fun save(c: Context, owner: String, repo: String, branch: String, path: String) {
        prefs(c).edit()
            .putString("owner", owner.trim())
            .putString("repo", repo.trim())
            .putString("branch", branch.trim().ifEmpty { "main" })
            .putString("path", path.trim().ifEmpty { "points.json" })
            .apply()
    }

    fun isSet(c: Context) = owner(c).isNotEmpty() && repo(c).isNotEmpty()
}
