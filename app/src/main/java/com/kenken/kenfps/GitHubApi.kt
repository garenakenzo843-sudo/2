package com.kenken.kenfps

import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** เรียก GitHub REST API (Contents API) ด้วย token ของแอดมิน ทำงานบนเธรดเบื้องหลังเท่านั้น */
object GitHubApi {
    class ApiResult(val ok: Boolean, val code: Int, val body: String)

    private fun request(method: String, url: String, token: String, jsonBody: String? = null): ApiResult {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            if (jsonBody != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.readText() ?: ""
            ApiResult(code in 200..299, code, body)
        } catch (e: Exception) {
            ApiResult(false, -1, e.message ?: "เชื่อมต่อไม่สำเร็จ")
        }
    }

    /** เช็คว่า token ใช้ได้จริงและเขียน repo นี้ได้ (ต้องมีสิทธิ์ push อย่างน้อย) */
    fun testToken(owner: String, repo: String, token: String): ApiResult =
        request("GET", "https://api.github.com/repos/$owner/$repo", token)

    /** อ่านไฟล์ คืนค่า (เนื้อหา, sha) หรือ null ถ้ายังไม่มีไฟล์ (404) */
    fun getFile(owner: String, repo: String, branch: String, path: String, token: String): Pair<String, String>? {
        val r = request("GET", "https://api.github.com/repos/$owner/$repo/contents/$path?ref=$branch", token)
        if (!r.ok) return null
        val o = JSONObject(r.body)
        val content = String(Base64.decode(o.getString("content").replace("\n", ""), Base64.DEFAULT), Charsets.UTF_8)
        return content to o.getString("sha")
    }

    /** เขียนไฟล์ (sha = null ถ้าเป็นไฟล์ใหม่ที่ยังไม่มีใน repo) */
    fun putFile(owner: String, repo: String, branch: String, path: String, token: String,
                content: String, message: String, sha: String?): ApiResult {
        val b64 = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val obj = JSONObject().put("message", message).put("content", b64).put("branch", branch)
        if (sha != null) obj.put("sha", sha)
        return request("PUT", "https://api.github.com/repos/$owner/$repo/contents/$path", token, obj.toString())
    }
}
