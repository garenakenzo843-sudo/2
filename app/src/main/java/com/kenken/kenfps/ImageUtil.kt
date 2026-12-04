package com.kenken.kenfps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

/** ย่อ/บีบอัดรูปให้เล็กพอจะฝังในเอกสาร Firestore ได้ (จำกัดเอกสารละ 1 MiB) */
object ImageUtil {
    private const val MAX_DIM = 320
    private const val MAX_BYTES_BASE64 = 350_000 // เผื่อที่ไว้สำหรับฟิลด์อื่นในเอกสารเดียวกัน

    /** คืนค่า Base64 ของรูป (data URL-less ดิบๆ) หรือ null ถ้าไฟล์ไม่ใช่รูปภาพที่อ่านได้ */
    fun toSmallJpegBase64(c: Context, uri: Uri): String? {
        val bytes = try { c.contentResolver.openInputStream(uri)?.use { it.readBytes() } } catch (e: Exception) { null } ?: return null
        val bmp = try { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) } catch (e: Exception) { null } ?: return null

        val scale = (MAX_DIM.toFloat() / maxOf(bmp.width, bmp.height)).coerceAtMost(1f)
        val scaled = if (scale < 1f)
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true)
        else bmp

        var quality = 85
        var out: ByteArray
        do {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            out = baos.toByteArray()
            quality -= 15
        } while (out.size * 4 / 3 > MAX_BYTES_BASE64 && quality > 20)

        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    fun decode(base64: String): Bitmap? = try {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: Exception) { null }
}
