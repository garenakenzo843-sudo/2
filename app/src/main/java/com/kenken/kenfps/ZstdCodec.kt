package com.kenken.kenfps

import android.content.Context
import com.github.luben.zstd.Zstd
import com.github.luben.zstd.ZstdDictCompress
import com.github.luben.zstd.ZstdDictDecompress

/** ทำแบบเดียวกับ process_bytes ในสคริปต์ต้นฉบับ: มีรหัสเริ่มต้นของ zstd อยู่แล้ว -> ถอด, ไม่มี -> เข้ารหัสกลับ
 *  รูปแบบหัวไฟล์ที่เข้ารหัส: [22 4a 00 ef][ขนาดไฟล์ก่อนเข้ารหัส 4 ไบต์ little-endian][เนื้อหา zstd] */
object ZstdCodec {
    /** ข้อความ error จริงจากครั้งล่าสุดที่ process() ล้มเหลว (ไว้ดีบัก เพราะ process() เองไม่โยน error ออกไป) */
    @Volatile var lastError: String? = null

    private val CUSTOM_MAGIC = byteArrayOf(0x22, 0x4a, 0x00, 0xef.toByte())
    private val ZSTD_FRAME_MAGIC = byteArrayOf(0x28, 0xb5.toByte(), 0x2f, 0xfd.toByte())
    private const val LEVEL = 3 // ค่าเริ่มต้นของไลบรารีต้นฉบับเมื่อไม่ได้ระบุ level

    private fun indexOf(data: ByteArray, pattern: ByteArray): Int {
        outer@ for (i in 0..data.size - pattern.size) {
            for (j in pattern.indices) if (data[i + j] != pattern[j]) continue@outer
            return i
        }
        return -1
    }

    /** คืนไฟล์ที่สลับสถานะแล้ว (ถอดถ้าเป็นไฟล์เข้ารหัส, เข้ารหัสถ้าเป็นไฟล์ถอดแล้ว) เหมือนสคริปต์ต้นฉบับทุกประการ */
    fun process(c: Context, data: ByteArray): ByteArray {
        return try {
            val dict = ZstdDict.bytes(c)
            val frameIdx = indexOf(data, ZSTD_FRAME_MAGIC)
            val result = if (frameIdx >= 0) {
                val frame = data.copyOfRange(frameIdx, data.size)
                val decompressor = ZstdDictDecompress(dict)
                val size = Zstd.getFrameContentSize(frame)
                Zstd.decompress(frame, decompressor, size.toInt())
            } else {
                val compressor = ZstdDictCompress(dict, LEVEL)
                val compressed = Zstd.compress(data, compressor)
                val lenBytes = ByteArray(4)
                var n = data.size
                for (i in 0..3) { lenBytes[i] = (n and 0xFF).toByte(); n = n ushr 8 }
                CUSTOM_MAGIC + lenBytes + compressed
            }
            lastError = null
            result
        } catch (e: Throwable) {
            lastError = (e.javaClass.simpleName + ": " + (e.message ?: "")).trim()
            data
        }
    }
}
