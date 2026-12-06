package com.kenken.kenfps

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** ไหลตามลำดับ: ดึงไฟล์ต้นฉบับที่แอดมินอัปโหลดไว้มาเอง -> แทนค่าใหม่ -> เข้ารหัสกลับ -> เลือกโฟลเดอร์ -> บันทึก
 *  ผู้ใช้ไม่ต้องมีไฟล์ถอดรหัสในเครื่องเอง ใช้ได้ทั้งตอนกด "เสร็จสิ้น" ครั้งแรก และตอน "บันทึกไฟล์" ซ้ำจากประวัติ */
class FinishFlowActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)
    private var statusView: TextView? = null

    // สำหรับโหมดเข้ารหัสใหม่ (จากหน้าแก้ไขข้อความ)
    private var fileToPointIds: Map<String, List<String>> = emptyMap()
    private var pointsById: Map<String, Point> = emptyMap()
    private var values: Map<String, String> = emptyMap()
    private var pendingFiles: MutableList<String> = mutableListOf()
    private val encodedBytes = HashMap<String, ByteArray>()
    private val failedFiles = ArrayList<String>()

    // สำหรับโหมดบันทึกซ้ำจากประวัติ (มีไบต์ที่เข้ารหัสไว้แล้ว ไม่ต้องเข้ารหัสซ้ำ)
    private var fromHistory = false
    private var lastError: String? = null

    private val PICK_TREE = 900

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        t = UiTheme.cur(this)
        fromHistory = intent.getBooleanExtra("fromHistory", false)

        val frame = FrameLayout(this)
        frame.addView(UiTheme.bgView(this, t), FrameLayout.LayoutParams(-1, -1))
        frame.addView(View(this).apply { setBackgroundColor(Color.parseColor("#22FFFFFF")) },
            FrameLayout.LayoutParams(-1, -1))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(60), dp(20), dp(32))
        }
        col.addView(TextView(this).apply {
            text = "กำลังเข้ารหัสไฟล์"; textSize = 20f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
        })
        val sv = TextView(this).apply {
            textSize = 13f; setTextColor(Color.WHITE); setShadowLayer(6f, 0f, 1f, t.accentDark)
            setPadding(0, dp(8), 0, 0)
        }
        statusView = sv
        col.addView(sv)
        frame.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(col) },
            FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)

        if (fromHistory) {
            val entryId = intent.getStringExtra("entryId") ?: ""
            val entry = HistoryStore.list(this).find { it.id == entryId }
            if (entry == null) { Toast.makeText(this, "ไม่พบรายการประวัตินี้", Toast.LENGTH_SHORT).show(); finish(); return }
            encodedBytes.putAll(HistoryStore.fileBytes(entry))
            statusView?.text = "พร้อมบันทึก ${encodedBytes.size} ไฟล์ (เลือกโฟลเดอร์ปลายทาง)"
            pickTree()
        } else {
            val pointIds = intent.getStringArrayListExtra("pointIds") ?: arrayListOf()
            val allPoints = PointsCache.lastLoaded.associateBy { it.id }
            val changed = pointIds.mapNotNull { allPoints[it] }
            pointsById = changed.associateBy { it.id }
            values = pointIds.associateWith { DraftStore.get(this, it) }
            fileToPointIds = changed.groupBy { it.file }.mapValues { e -> e.value.map { it.id } }
            pendingFiles = fileToPointIds.keys.toMutableList()
            if (pendingFiles.isEmpty()) { Toast.makeText(this, "ไม่มีจุดที่ต้องเข้ารหัส", Toast.LENGTH_SHORT).show(); finish(); return }
            processNextFile()
        }
    }

    /** ดึงไฟล์ต้นฉบับจาก GitHub เอง ทีละไฟล์ ไม่ต้องให้ผู้ใช้เลือกไฟล์จากเครื่อง */
    private fun processNextFile() {
        if (pendingFiles.isEmpty()) {
            if (encodedBytes.isEmpty()) {
                val reason = lastError ?: "ไฟล์ต้นฉบับยังไม่ถูกอัปโหลดจากแอดมิน"
                Toast.makeText(this, "ไม่สามารถเข้ารหัสไฟล์ใดได้เลย: $reason", Toast.LENGTH_LONG).show()
                finish(); return
            }
            val note = if (failedFiles.isNotEmpty())
                " (ข้าม: ${failedFiles.joinToString(", ")}${if (lastError != null) " - $lastError" else " เพราะยังไม่มีไฟล์ต้นฉบับ"})" else ""
            statusView?.text = "เข้ารหัสครบแล้ว ${encodedBytes.size} ไฟล์$note กำลังเลือกโฟลเดอร์ปลายทาง"
            pickTree()
            return
        }
        val name = pendingFiles.removeAt(0)
        statusView?.text = "กำลังดึงไฟล์ต้นฉบับ: $name"
        Thread {
            var ok = false
            try {
                val src = RemoteSourceRepo.get(this, name)
                ok = if (src != null) encodeFile(name, src) else false
            } catch (e: Throwable) {
                lastError = e.message ?: e.toString()
            }
            runOnUiThread {
                if (!ok) failedFiles.add(name)
                processNextFile()
            }
        }.start()
    }

    private fun pickTree() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        startActivityForResult(i, PICK_TREE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK_TREE) return
        if (resultCode != Activity.RESULT_OK || data == null) {
            Toast.makeText(this, "ยกเลิกแล้ว", Toast.LENGTH_SHORT).show(); finish(); return
        }
        val tree = data.data ?: return
        try { contentResolver.takePersistableUriPermission(tree,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (e: Exception) {}
        statusView?.text = "กำลังบันทึกลงโฟลเดอร์..."
        Thread {
            var ok = false
            var err: String? = null
            try {
                ok = SaveToFolder.write(this, tree, encodedBytes)
            } catch (e: Throwable) { err = e.message ?: e.toString() }
            runOnUiThread {
                if (ok) {
                    if (!fromHistory) {
                        HistoryStore.add(this, values, encodedBytes)
                        DraftStore.clear(this, values.keys)
                    }
                    Toast.makeText(this, "บันทึกสำเร็จ (${encodedBytes.size} ไฟล์ + ไฟล์เครดิต)", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "บันทึกไม่สำเร็จ" + (if (err != null) ": $err" else ""), Toast.LENGTH_LONG).show()
                }
                finish()
            }
        }.start()
    }

    /** แทนที่ค่าทุกจุดที่แก้ของไฟล์นี้ในไฟล์ต้นฉบับ แล้วเข้ารหัสกลับ */
    private fun encodeFile(name: String, sourceBytes: ByteArray): Boolean {
        return try {
            var text = String(sourceBytes, Charsets.UTF_8)
            for (pid in fileToPointIds[name] ?: emptyList()) {
                val p = pointsById[pid] ?: continue
                val newVal = values[pid] ?: continue
                if (newVal.isBlank()) continue
                text = LineParser.replaceValue(text, p.key, newVal)
            }
            val encoded = ZstdCodec.process(this, text.toByteArray(Charsets.UTF_8))
            if (ZstdCodec.lastError != null) {
                lastError = "เข้ารหัสไม่สำเร็จ: ${ZstdCodec.lastError}"
                return false
            }
            encodedBytes[name] = encoded
            true
        } catch (e: Throwable) {
            lastError = e.message ?: e.toString()
            false
        }
    }
}
