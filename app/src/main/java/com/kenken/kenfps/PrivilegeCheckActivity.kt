package com.kenken.kenfps

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** ด่านแรกของแอป: เลือก Root หรือ Shizuku ต้องเชื่อมต่อสำเร็จก่อนถึงจะไปต่อได้ */
class PrivilegeCheckActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)
    private var statusView: TextView? = null
    private var nextBtn: TextView? = null
    private var lastReady = false

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Privileged.init(this)
        t = UiTheme.cur(this)

        if (Session.isLoggedIn(this)) {
            startActivity(Intent(this, MainActivity::class.java)); finish(); return
        }

        val frame = FrameLayout(this)
        frame.addView(UiTheme.bgView(this, t), FrameLayout.LayoutParams(-1, -1))
        frame.addView(View(this).apply { setBackgroundColor(Color.parseColor("#22FFFFFF")) },
            FrameLayout.LayoutParams(-1, -1))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(60), dp(20), dp(32))
        }
        col.addView(TextView(this).apply {
            text = "✦ Flag Overlay"; textSize = 26f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
        })
        col.addView(TextView(this).apply {
            text = "เลือกวิธีเชื่อมต่อสิทธิ์ระบบก่อนเริ่มใช้งาน"; textSize = 13f
            setTextColor(Color.WHITE); setShadowLayer(6f, 0f, 1f, t.accentDark)
            setPadding(0, dp(4), 0, dp(16))
        })

        val card = UiTheme.cardLayout(this)
        val row = LinearLayout(this)
        val chips = ArrayList<TextView>()
        fun styleChips() {
            val cur = Privileged.mode(this)
            for ((i, ch) in chips.withIndex()) {
                val on = i == cur
                ch.setTextColor(if (on) Color.WHITE else t.accentDark)
                ch.background = UiTheme.box(this, if (on) t.accent else UiTheme.cardSoft, 16, Color.WHITE, 2)
            }
        }
        val labels = arrayOf("🔓 Root", "🔗 Shizuku")
        for (i in 0..1) {
            val chip = TextView(this).apply {
                text = labels[i]; textSize = 15f; typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER; setPadding(dp(4), dp(14), dp(4), dp(14))
                setOnClickListener { Privileged.setMode(this@PrivilegeCheckActivity, i); styleChips(); refresh() }
            }
            UiTheme.pressable(chip)
            chips.add(chip)
            row.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) leftMargin = dp(8) })
        }
        card.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        val sv = TextView(this).apply {
            textSize = 13f; setTextColor(UiTheme.text); text = "ยังไม่ได้เช็คสถานะ"
            setPadding(dp(4), 0, dp(4), dp(10))
        }
        statusView = sv
        card.addView(sv)
        card.addView(UiTheme.button(this, t, "เช็คสถานะ") { refresh() },
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        val next = UiTheme.button(this, t, "ถัดไป →", primary = true) { goNext() }
        next.alpha = 0.5f
        nextBtn = next
        card.addView(next)
        card.addView(TextView(this).apply {
            text = "Shizuku: เปิดแอป Shizuku แล้วกด Start ก่อน จากนั้นกลับมาเช็คสถานะที่นี่"
            textSize = 11.5f; setTextColor(UiTheme.dim); setPadding(dp(4), dp(10), 0, 0)
        })

        col.addView(card)
        styleChips()
        frame.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(col) },
            FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)
        refresh()
    }

    private fun goNext() {
        if (!lastReady) { Toast.makeText(this, "ยังไม่พร้อม กด \"เช็คสถานะ\" และเชื่อมต่อให้สำเร็จก่อน", Toast.LENGTH_LONG).show(); return }
        startActivity(Intent(this, LoginActivity::class.java)); finish()
    }

    private fun refresh() {
        val sv = statusView ?: return
        sv.text = "กำลังเช็คสถานะ..."
        Thread {
            val st = Privileged.check(this)
            val mode = Privileged.mode(this)
            val ready = if (mode == Privileged.SHIZUKU) st.shizuku == 3 else st.root
            val txt = (if (ready) "✅ เชื่อมต่อแล้ว: ${Privileged.modeName(mode)}"
                       else "⚠️ ยังไม่เชื่อมต่อ (โหมดที่เลือก: ${Privileged.modeName(mode)})") +
                "\nRoot: " + (if (st.root) "พร้อมใช้ ✅" else "ไม่พบหรือไม่ได้อนุญาต ❌") +
                "\nShizuku: " + when (st.shizuku) {
                    0 -> "ไม่ได้ติดตั้ง"; 1 -> "ยังไม่ได้เปิดใช้งาน"; 2 -> "ทำงานอยู่ แต่ยังไม่ได้ให้สิทธิ์"; else -> "พร้อมใช้ ✅"
                }
            runOnUiThread {
                sv.text = txt
                lastReady = ready
                nextBtn?.alpha = if (ready) 1f else 0.5f
            }
        }.start()
    }
}
