package com.kenken.kenfps

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** ไหลตามลำดับ: ให้ผู้ใช้เลือกไฟล์ถอดรหัสของแต่ละไฟล์ที่ถูกแก้ -> แทนค่าใหม่ -> เข้ารหัสกลับ -> เลือกโฟลเดอร์ -> บันทึก
 *  ใช้ได้ทั้งตอนกด "เสร็จสิ้น" ครั้งแรก (พร้อมลบร่างที่ยังไม่บันทึก) และตอน "บันทึกไฟล์" ซ้ำจากประวัติ (encoded แล้วจึงไม่ต้องทำซ้ำ) */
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

    // สำหรับโหมดบันทึกซ้ำจากประวัติ (มีไบต์ที่เข้ารหัสไว้แล้ว ไม่ต้องขอไฟล์ถอดรหัสอีก)
    private var fromHistory = false

    private val PICK_FILE_BASE = 800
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
            text = "⚙️ กำลังเข้ารหัสไฟล์"; textSize = 20f; typeface = Typeface.DEFAULT_BOLD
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
            askNextFile()
        }
    }

    private fun askNextFile() {
        if (pendingFiles.isEmpty()) {
            statusView?.text = "เข้ารหัสครบทุกไฟล์แล้ว (${encodedBytes.size} ไฟล์) กำลังเลือกโฟลเดอร์ปลายทาง"
            pickTree()
            return
        }
        val name = pendingFiles[0]
        statusView?.text = "เลือกไฟล์ที่ถอดรหัสแล้วของ: $name"
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
        }
        startActivityForResult(i, PICK_FILE_BASE)
    }

    private fun pickTree() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        startActivityForResult(i, PICK_TREE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK || data == null) {
            Toast.makeText(this, "ยกเลิกแล้ว", Toast.LENGTH_SHORT).show(); finish(); return
        }
        if (requestCode == PICK_FILE_BASE) {
            val uri = data.data ?: return
            val name = pendingFiles.removeAt(0)
            Thread {
                val ok = encodeFile(name, uri)
                runOnUiThread {
                    if (!ok) Toast.makeText(this, "ไฟล์ \"$name\" เข้ารหัสไม่สำเร็จ (ข้ามไฟล์นี้)", Toast.LENGTH_LONG).show()
                    askNextFile()
                }
            }.start()
        } else if (requestCode == PICK_TREE) {
            val tree = data.data ?: return
            try { contentResolver.takePersistableUriPermission(tree,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (e: Exception) {}
            statusView?.text = "กำลังบันทึกลงโฟลเดอร์..."
            Thread {
                val ok = SaveToFolder.write(this, tree, encodedBytes)
                runOnUiThread {
                    if (ok) {
                        if (!fromHistory) {
                            HistoryStore.add(this, values, encodedBytes)
                            DraftStore.clear(this, values.keys)
                        }
                        Toast.makeText(this, "บันทึกสำเร็จ (${encodedBytes.size} ไฟล์ + ไฟล์เครดิต)", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "บันทึกไม่สำเร็จ", Toast.LENGTH_LONG).show()
                    }
                    finish()
                }
            }.start()
        }
    }

    /** อ่านไฟล์ที่ถอดรหัสแล้ว แทนที่ค่าทุกจุดที่แก้ของไฟล์นี้ แล้วเข้ารหัสกลับ */
    private fun encodeFile(name: String, uri: Uri): Boolean {
        return try {
            var text = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText() ?: return false
            for (pid in fileToPointIds[name] ?: emptyList()) {
                val p = pointsById[pid] ?: continue
                val newVal = values[pid] ?: continue
                if (newVal.isBlank()) continue
                text = LineParser.replaceValue(text, p.key, newVal)
            }
            val encoded = ZstdCodec.process(this, text.toByteArray(Charsets.UTF_8))
            encodedBytes[name] = encoded
            true
        } catch (e: Exception) { false }
    }
}
