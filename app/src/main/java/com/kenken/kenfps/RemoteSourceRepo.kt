package com.kenken.kenfps

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** ไฟล์ต้นฉบับ (ถอดรหัสแล้ว) ที่แอดมินอัปโหลดไว้ใน repo โฟลเดอร์ sources/
 *  ผู้ใช้ทั่วไปไม่ต้องมีไฟล์นี้ในเครื่องเอง แอปดึงมาเองตอนกด "เสร็จสิ้น" */
object RemoteSourceRepo {
    fun sourcePath(fileName: String): String =
        "sources/" + URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")

    private fun rawUrl(fileName: String): String =
        "https://raw.githubusercontent.com/${PublicConfig.OWNER}/${PublicConfig.REPO}/${PublicConfig.BRANCH}/${sourcePath(fileName)}"

    private fun cacheFile(c: Context, fileName: String): File {
        val dir = File(c.filesDir, "sources"); dir.mkdirs()
        return File(dir, fileName.replace(File.separatorChar, '_'))
    }

    /** ดึงไฟล์ล่าสุดจาก GitHub (ไม่ต้องมี token เพราะเก็บไว้ใน repo สาธารณะ) ถ้าเน็ตล่มจะใช้ไฟล์ที่แคชไว้ครั้งก่อนแทน
     *  คืนค่า null ถ้าไม่มีทั้งไฟล์บน GitHub และไฟล์แคช (แปลว่าแอดมินยังไม่ได้อัปโหลดไฟล์นี้) */
    fun get(c: Context, fileName: String): ByteArray? {
        try {
            val conn = URL(rawUrl(fileName)).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000; conn.readTimeout = 20000
            if (conn.responseCode in 200..299) {
                val bytes = conn.inputStream.readBytes()
                try { cacheFile(c, fileName).writeBytes(bytes) } catch (e: Exception) { }
                return bytes
            }
        } catch (e: Exception) { }
        val f = cacheFile(c, fileName)
        return if (f.exists()) f.readBytes() else null
    }
}
