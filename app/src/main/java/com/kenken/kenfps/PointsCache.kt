package com.kenken.kenfps

/** แคชรายการจุดแก้ไขล่าสุดไว้ในหน่วยความจำ (ใช้ส่งต่อระหว่างหน้าแก้ไขกับหน้าขั้นตอนเข้ารหัส โดยไม่ต้องยัดผ่าน Intent) */
object PointsCache {
    @Volatile var lastLoaded: List<Point> = emptyList()
}
