package com.kenken.kenfps

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

/** หน้าผู้ใช้ทั่วไป: ดึงจุดแก้ไขที่แอดมินตั้งไว้มาแสดง ให้พิมพ์ข้อความใหม่ แล้วกด "เสร็จสิ้น" */
class UserPointsActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)
    private var points: List<Point> = emptyList()
    private var query = ""
    private var selectedCategory = "ทั้งหมด"
    private lateinit var adapter: Adapter
    private var statusView: TextView? = null
    private var categoryRow: LinearLayout? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        t = UiTheme.cur(this)

        val frame = FrameLayout(this)
        frame.addView(UiTheme.bgView(this, t), FrameLayout.LayoutParams(-1, -1))
        frame.addView(View(this).apply { setBackgroundColor(Color.parseColor("#22FFFFFF")) },
            FrameLayout.LayoutParams(-1, -1))

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(44), dp(16), dp(16))
        }
        root.addView(TextView(this).apply {
            text = "แก้ไขข้อความ"; textSize = 20f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
        })
        val sv = TextView(this).apply {
            textSize = 12f; setTextColor(Color.WHITE); setShadowLayer(6f, 0f, 1f, t.accentDark)
            setPadding(0, dp(2), 0, dp(8))
        }
        statusView = sv
        root.addView(sv)

        val topRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val search = EditText(this).apply {
            hint = "ค้นหา"; textSize = 13f; setTextColor(UiTheme.text); setHintTextColor(UiTheme.dim)
            setSingleLine(); inputType = InputType.TYPE_CLASS_TEXT
            background = UiTheme.box(this@UserPointsActivity, Color.parseColor("#F2FFFFFF"), 14, UiTheme.line, 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) { query = s?.toString().orEmpty(); adapter.reload() }
            })
        }
        topRow.addView(search, LinearLayout.LayoutParams(0, -2, 1f))
        topRow.addView(TextView(this).apply {
            text = "⟳"; textSize = 18f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = UiTheme.box(this@UserPointsActivity, t.accent, 14)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnClickListener { load() }
        }, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) })
        root.addView(topRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

        val catScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val catRow = LinearLayout(this)
        categoryRow = catRow
        catScroll.addView(catRow)
        root.addView(catScroll, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

        adapter = Adapter()
        val lv = ListView(this).apply {
            this.adapter = this@UserPointsActivity.adapter
            divider = null; dividerHeight = dp(6)
            selector = ColorDrawable(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        root.addView(lv, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(UiTheme.button(this, t, "เสร็จสิ้น", primary = true) { finishPressed() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10); bottomMargin = BottomNav.heightPx(this@UserPointsActivity) })

        frame.addView(root, FrameLayout.LayoutParams(-1, -1))
        BottomNav.attach(this, frame, t, BottomNav.Tab.EDIT)
        setContentView(frame)
        load()
    }

    private fun updateStatus(fromCache: Boolean) {
        val ts = RemotePointsRepo.lastFetchedAt(this)
        val whenText = if (ts == 0L) "ยังไม่เคยดึงข้อมูล" else {
            val mins = (System.currentTimeMillis() - ts) / 60000
            if (mins < 1) "อัปเดตล่าสุด: เมื่อสักครู่" else "อัปเดตล่าสุด: $mins นาทีที่แล้ว"
        }
        statusView?.text = "$whenText • ${points.size} จุดแก้ไข" + (if (fromCache) " (ใช้ข้อมูลที่เคยดึงไว้)" else "")
    }

    private fun load() {
        points = RemotePointsRepo.cached(this)
        PointsCache.lastLoaded = points
        updateStatus(true)
        rebuildCategoryChips()
        adapter.reload()
        RemotePointsRepo.refresh(this) { ok, pts ->
            runOnUiThread {
                points = pts
                PointsCache.lastLoaded = points
                updateStatus(!ok)
                rebuildCategoryChips()
                adapter.reload()
                if (!ok) Toast.makeText(this, "ดึงข้อมูลใหม่ไม่สำเร็จ ใช้ข้อมูลเดิมที่มีอยู่", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun rebuildCategoryChips() {
        val row = categoryRow ?: return
        row.removeAllViews()
        val cats = listOf("ทั้งหมด") + points.map { it.category }.distinct().sorted()
        if (!cats.contains(selectedCategory)) selectedCategory = "ทั้งหมด"
        for (cat in cats) {
            val on = cat == selectedCategory
            val chip = TextView(this).apply {
                text = cat; textSize = 12.5f; typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(if (on) Color.WHITE else t.accentDark)
                background = UiTheme.box(this@UserPointsActivity, if (on) t.accent else UiTheme.cardSoft, 14, Color.WHITE, 1)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                setOnClickListener {
                    selectedCategory = cat
                    rebuildCategoryChips()
                    adapter.reload()
                }
            }
            UiTheme.pressable(chip)
            row.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(6) })
        }
    }

    private fun finishPressed() {
        val drafts = DraftStore.allNonEmpty(this)
        val changed = points.filter { drafts.containsKey(it.id) }
        if (changed.isEmpty()) {
            Toast.makeText(this, "ยังไม่มีข้อความที่แก้ไข", Toast.LENGTH_SHORT).show(); return
        }
        val files = changed.map { it.file }.distinct()
        AlertDialog.Builder(this)
            .setTitle("สรุปก่อนเสร็จสิ้น")
            .setMessage("มีการแก้ไข ${changed.size} จุด ในไฟล์: ${files.joinToString(", ")}\n\n" +
                "ขั้นต่อไปจะให้เลือกไฟล์ที่ถอดรหัสแล้วของแต่ละไฟล์ข้างต้นจากเครื่อง เพื่อเข้ารหัสกลับ")
            .setPositiveButton("ดำเนินการต่อ") { _, _ ->
                val intent = Intent(this, FinishFlowActivity::class.java)
                intent.putStringArrayListExtra("pointIds", ArrayList(changed.map { it.id }))
                startActivity(intent)
            }
            .setNegativeButton("ยกเลิก", null)
            .show()
    }

    private inner class Adapter : BaseAdapter() {
        var items: List<Point> = emptyList()
        fun reload() {
            val q = query.trim().lowercase()
            items = points.filter { p ->
                (selectedCategory == "ทั้งหมด" || p.category == selectedCategory) &&
                (q.isEmpty() || p.label.lowercase().contains(q))
            }
            notifyDataSetChanged()
        }
        override fun getCount() = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val row = (convertView?.tag as? Row) ?: Row()
            row.bind(items[position])
            return row.root
        }
    }

    private inner class Row {
        var id = ""
        var binding = false
        val root = LinearLayout(this@UserPointsActivity)
        private val label = TextView(this@UserPointsActivity)
        private val orig = TextView(this@UserPointsActivity)
        private val input = EditText(this@UserPointsActivity)

        init {
            root.orientation = LinearLayout.VERTICAL
            root.setPadding(dp(12), dp(10), dp(12), dp(10))
            root.background = UiTheme.box(this@UserPointsActivity, UiTheme.card, 16, Color.WHITE, 2)

            label.textSize = 13.5f; label.setTextColor(UiTheme.text); label.typeface = Typeface.DEFAULT_BOLD
            orig.textSize = 11.5f; orig.setTextColor(UiTheme.dim)
            orig.maxLines = 2; orig.ellipsize = TextUtils.TruncateAt.END

            input.textSize = 13f; input.setTextColor(UiTheme.text)
            input.background = UiTheme.box(this@UserPointsActivity, Color.WHITE, 10, UiTheme.line, 1)
            input.setPadding(dp(10), dp(6), dp(10), dp(6))
            input.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (!binding && id.isNotEmpty()) DraftStore.set(this@UserPointsActivity, id, s?.toString().orEmpty())
                }
            })

            root.addView(label, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(2) })
            root.addView(orig, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
            root.addView(input, LinearLayout.LayoutParams(-1, -2))
            root.tag = this
        }

        fun bind(p: Point) {
            id = p.id
            label.text = "${p.label}  •  ${p.category}"
            orig.text = "เดิม: ${p.original}"
            binding = true
            input.hint = "พิมพ์ข้อความใหม่..."
            input.setText(DraftStore.get(this@UserPointsActivity, p.id))
            binding = false
        }
    }
}
