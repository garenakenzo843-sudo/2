package com.kenken.kenfps

import android.content.Context

/** โหลดพจนานุกรม zstd ที่ฝังไว้ในแอป (เก็บแบบ XOR กันดูตรงๆ ง่ายๆ ไม่ใช่การเข้ารหัสระดับสูง) */
object ZstdDict {
    private val KEY = byteArrayOf(0x4b, 0x45, 0x4e, 0x46, 0x50, 0x53, 0x7a, 0x73, 0x74, 0x64) // "KENFPSzstd"
    private var cached: ByteArray? = null

    fun bytes(c: Context): ByteArray {
        cached?.let { return it }
        val obf = c.assets.open("dict.obf").use { it.readBytes() }
        val out = ByteArray(obf.size)
        for (i in obf.indices) out[i] = (obf[i].toInt() xor KEY[i % KEY.size].toInt()).toByte()
        cached = out
        return out
    }
}
