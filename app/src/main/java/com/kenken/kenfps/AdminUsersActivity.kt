package com.kenken.kenfps

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** แอดมินดูรายชื่อผู้ใช้ทั้งหมดแบบเรียลไทม์ (ชื่อ, รูป, ออนไลน์/ออฟไลน์) ผู้ใช้ทั่วไปเข้าหน้านี้ไม่ได้ */
class AdminUsersActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)
    private var reg: ListenerRegistration? = null
    private var all: List<UserInfo> = emptyList()
    private var query = ""
    private lateinit var adapter: Adapter
    private var countView: TextView? = null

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
            text = "👥 ผู้ใช้ทั้งหมด"; textSize = 20f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
        })
        val cv = TextView(this).apply {
            textSize = 12f; setTextColor(Color.WHITE); setShadowLayer(6f, 0f, 1f, t.accentDark)
            setPadding(0, dp(2), 0, dp(8))
        }
        countView = cv
        root.addView(cv)

        val search = EditText(this).apply {
            hint = "🔍 ค้นหาชื่อผู้ใช้"; textSize = 13f; setTextColor(UiTheme.text); setHintTextColor(UiTheme.dim)
            setSingleLine(); inputType = InputType.TYPE_CLASS_TEXT
            background = UiTheme.box(this@AdminUsersActivity, Color.parseColor("#F2FFFFFF"), 14, UiTheme.line, 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) { query = s?.toString().orEmpty(); adapter.reload() }
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

        adapter = Adapter()
        val lv = ListView(this).apply {
            this.adapter = this@AdminUsersActivity.adapter
            divider = null; dividerHeight = dp(6)
            selector = ColorDrawable(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        root.addView(lv, LinearLayout.LayoutParams(-1, 0, 1f))

        frame.addView(root, FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)

        reg = AuthRepo.listenUsers { users ->
            runOnUiThread {
                all = users.sortedWith(compareByDescending<UserInfo> { it.online }.thenByDescending { it.lastSeen })
                val online = all.count { it.online }
                countView?.text = "ทั้งหมด ${all.size} คน • ออนไลน์ $online คน"
                adapter.reload()
            }
        }
    }

    override fun onDestroy() {
        reg?.remove()
        super.onDestroy()
    }

    private inner class Adapter : BaseAdapter() {
        var items: List<UserInfo> = emptyList()
        fun reload() {
            val q = query.trim().lowercase()
            items = if (q.isEmpty()) all else all.filter {
                it.username.lowercase().contains(q) || it.displayName.lowercase().contains(q)
            }
            notifyDataSetChanged()
        }
        override fun getCount() = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val u = items[position]
            val row = LinearLayout(this@AdminUsersActivity).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = UiTheme.box(this@AdminUsersActivity, UiTheme.card, 16, Color.WHITE, 2)
            }
            val avatar = ImageView(this@AdminUsersActivity).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                val bmp = u.photoBase64?.let { ImageUtil.decode(it) }
                if (bmp != null) setImageBitmap(bmp)
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(t.accent) }
                clipToOutline = true
                outlineProvider = object : android.view.ViewOutlineProvider() {
                    override fun getOutline(v: View, o: android.graphics.Outline) { o.setOval(0, 0, v.width, v.height) }
                }
            }
            row.addView(avatar, LinearLayout.LayoutParams(dp(40), dp(40)).apply { rightMargin = dp(10) })

            val col = LinearLayout(this@AdminUsersActivity).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this@AdminUsersActivity).apply {
                text = u.displayName; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(UiTheme.text)
            })
            val fmt = SimpleDateFormat("d MMM HH:mm", Locale("th"))
            col.addView(TextView(this@AdminUsersActivity).apply {
                text = "@${u.username} • " + if (u.lastSeen > 0) fmt.format(Date(u.lastSeen)) else "ไม่เคยเข้าใช้งาน"
                textSize = 11.5f; setTextColor(UiTheme.dim)
            })
            row.addView(col, LinearLayout.LayoutParams(0, -2, 1f))

            row.addView(TextView(this@AdminUsersActivity).apply {
                text = if (u.online) "🟢 ออนไลน์" else "⚪ ออฟไลน์"
                textSize = 12f; setTextColor(if (u.online) Color.parseColor("#2E8B57") else UiTheme.dim)
            })
            return row
        }
    }
}
