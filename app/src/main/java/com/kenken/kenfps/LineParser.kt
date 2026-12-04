package com.kenken.kenfps

/** แยกไฟล์ที่ถอดรหัสแล้ว (รูปแบบ "รหัส = ข้อความ" คั่นด้วย \r) ออกเป็นรายการ key/value */
object LineParser {
    data class Entry(val key: String, val value: String)

    fun parse(text: String): List<Entry> {
        val sep = if (text.contains('\r')) '\r' else '\n'
        val out = ArrayList<Entry>()
        for (raw in text.split(sep)) {
            if (raw.isEmpty()) continue
            val idx = raw.indexOf(" = ")
            if (idx < 0) continue
            out.add(Entry(raw.substring(0, idx), raw.substring(idx + 3)))
        }
        return out
    }

    /** แทนที่เฉพาะค่าของ key หนึ่งบรรทัด คงทุกอย่างที่เหลือไว้ทุกไบต์ */
    fun replaceValue(text: String, key: String, newValue: String): String {
        val sep = if (text.contains('\r')) '\r' else '\n'
        val parts = text.split(sep).toMutableList()
        for (i in parts.indices) {
            val raw = parts[i]
            val idx = raw.indexOf(" = ")
            if (idx >= 0 && raw.substring(0, idx) == key) {
                parts[i] = raw.substring(0, idx + 3) + newValue
            }
        }
        return parts.joinToString(sep.toString())
    }
}
