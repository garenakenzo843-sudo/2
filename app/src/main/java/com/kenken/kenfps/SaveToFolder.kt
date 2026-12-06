package com.kenken.kenfps

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/** เขียนไฟล์ที่เข้ารหัสแล้ว + ไฟล์เครดิตเปล่า 2 ไฟล์ ลงในโฟลเดอร์ที่ผู้ใช้เลือก */
object SaveToFolder {
    val CREDIT_FILES = listOf("App By KENKEN", "Participants By Zstd")

    fun write(c: Context, treeUri: Uri, files: Map<String, ByteArray>): Boolean {
        return try {
            val dir = DocumentFile.fromTreeUri(c, treeUri) ?: return false
            for ((name, bytes) in files) {
                dir.findFile(name)?.delete()
                val f = dir.createFile("application/octet-stream", name) ?: return false
                c.contentResolver.openOutputStream(f.uri)?.use { it.write(bytes) } ?: return false
            }
            for (name in CREDIT_FILES) {
                dir.findFile(name)?.delete()
                dir.createFile("application/octet-stream", name)
            }
            true
        } catch (e: Throwable) { false }
    }
}
