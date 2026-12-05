package com.kenken.kenfps

import android.app.Activity
import android.app.AlertDialog
import android.graphics.drawable.ColorDrawable
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

/** รายการบรรทัดในไฟล์ภาษา 1 ไฟล์ แตะบรรทัดเพื่อสร้าง/แก้ "จุดแก้ไข" ให้ผู้ใช้ทั่วไป */
class FileLinesActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)
    private lateinit var fileName: String
    private var entries: List<LineParser.Entry> = emptyList()
    private var query = ""
    private lateinit var adapter: Adapter

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        t = UiTheme.cur(this)
        fileName = intent.getStringExtra("name") ?: "ไฟล์"
        val uriStr = intent.getStringExtra("uri") ?: ""

        val frame = FrameLayout(this)
        frame.addView(UiTheme.bgView(this, t), FrameLayout.LayoutParams(-1, -1))
        frame.addView(View(this).apply { setBackgroundColor(Color.parseColor("#22FFFFFF")) },
            FrameLayout.LayoutParams(-1, -1))

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(44), dp(16), dp(16))
        }
        root.addView(TextView(this).apply {
            text = "$fileName"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
            setPadding(0, 0, 0, dp(10))
        })

        val search = EditText(this).apply {
            hint = "ค้นหา รหัส หรือ ข้อความเดิม"
            textSize = 13f; setTextColor(UiTheme.text); setHintTextColor(UiTheme.dim)
            setSingleLine(); inputType = InputType.TYPE_CLASS_TEXT
            background = UiTheme.box(this@FileLinesActivity, Color.parseColor("#F2FFFFFF"), 14, UiTheme.line, 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: android.text.Editable?) {
                    query = s?.toString().orEmpty(); adapter.reload()
                }
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

        adapter = Adapter()
        val lv = ListView(this).apply {
            this.adapter = this@FileLinesActivity.adapter
            divider = null; dividerHeight = dp(6)
            selector = ColorDrawable(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        root.addView(lv, LinearLayout.LayoutParams(-1, 0, 1f))

        frame.addView(root, FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)

        Thread {
            val text = try {
                contentResolver.openInputStream(Uri.parse(uriStr))?.bufferedReader(Charsets.UTF_8)?.readText()
            } catch (e: Exception) { null }
            runOnUiThread {
                if (text == null) {
                    Toast.makeText(this, "เปิดไฟล์ไม่ได้ (อาจถูกย้ายหรือลบ)", Toast.LENGTH_LONG).show()
                    finish(); return@runOnUiThread
                }
                entries = LineParser.parse(text)
                adapter.reload()
            }
        }.start()
    }

    private fun existingPoint(key: String): Point? =
        PointsStore.load(this).find { it.file == fileName && it.key == key }

    private fun openEditor(entry: LineParser.Entry) {
        val existing = existingPoint(entry.key)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        box.addView(TextView(this).apply {
            text = "ข้อความเดิม: ${entry.value}"; textSize = 13f; setTextColor(UiTheme.text)
            setPadding(0, 0, 0, dp(10))
        })
        val label = EditText(this).apply {
            hint = "ชื่อที่ให้ผู้ใช้เห็น (อ่านง่าย)"
            setText(existing?.label ?: "")
            setSingleLine()
            setTextColor(UiTheme.text); setHintTextColor(UiTheme.dim)
            background = UiTheme.box(this@FileLinesActivity, Color.WHITE, 12, UiTheme.line, 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        box.addView(label, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

        val existingCats = PointsStore.load(this).map { it.category }.distinct()
        val category = EditText(this).apply {
            hint = "หมวดหมู่ เช่น ไอเทม, ปีใหม่, UI ทั่วไป"
            setText(existing?.category ?: "")
            setSingleLine()
            setTextColor(UiTheme.text); setHintTextColor(UiTheme.dim)
            background = UiTheme.box(this@FileLinesActivity, Color.WHITE, 12, UiTheme.line, 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        box.addView(category)
        if (existingCats.isNotEmpty()) {
            box.addView(TextView(this).apply {
                text = "หมวดที่เคยใช้: ${existingCats.joinToString(", ")}"
                textSize = 11f; setTextColor(UiTheme.dim); setPadding(dp(2), dp(4), 0, 0)
            })
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(if (existing != null) "แก้ไขจุดแก้ไข" else "สร้างจุดแก้ไขใหม่")
            .setView(box)
            .setPositiveButton(if (existing != null) "บันทึก" else "เพิ่มจุดนี้") { _, _ ->
                val l = label.text.toString().trim()
                if (l.isNotEmpty()) {
                    val cat = category.text.toString().trim().ifEmpty { "ทั่วไป" }
                    PointsStore.upsert(this, Point(
                        id = existing?.id ?: PointsStore.newId(),
                        file = fileName, key = entry.key, label = l, original = entry.value, category = cat
                    ))
                    Toast.makeText(this, "บันทึกจุดแก้ไขแล้ว", Toast.LENGTH_SHORT).show()
                    adapter.reload()
                }
            }
            .setNegativeButton("ยกเลิก", null)
        if (existing != null) {
            builder.setNeutralButton("ลบจุดนี้") { _, _ ->
                PointsStore.remove(this, existing.id)
                Toast.makeText(this, "ลบแล้ว", Toast.LENGTH_SHORT).show()
                adapter.reload()
            }
        }
        builder.show()
    }

    private inner class Adapter : BaseAdapter() {
        var items: List<LineParser.Entry> = emptyList()
        fun reload() {
            val q = query.trim().lowercase()
            items = if (q.isEmpty()) entries
                    else entries.filter { it.key.lowercase().contains(q) || it.value.lowercase().contains(q) }
            notifyDataSetChanged()
        }
        override fun getCount() = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val e = items[position]
            val existing = existingPoint(e.key)
            val row = LinearLayout(this@FileLinesActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = UiTheme.box(this@FileLinesActivity,
                    if (existing != null) Color.parseColor("#E6D9FFE0") else UiTheme.card, 14, Color.WHITE, 1)
                setOnClickListener { openEditor(e) }
            }
            row.addView(TextView(this@FileLinesActivity).apply {
                text = e.key; textSize = 11f; setTextColor(UiTheme.dim)
            })
            row.addView(TextView(this@FileLinesActivity).apply {
                text = e.value; textSize = 13f; setTextColor(UiTheme.text)
                maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
            })
            if (existing != null) {
                row.addView(TextView(this@FileLinesActivity).apply {
                    text = "${existing.category} - ${existing.label}"
                    textSize = 11.5f; setTextColor(t.accentDark); setPadding(0, dp(4), 0, 0)
                })
            }
            return row
        }
    }
}
