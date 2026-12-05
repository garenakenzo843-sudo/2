package com.kenken.kenfps

import android.content.Intent
import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** ประวัติทุกครั้งที่กด "เสร็จสิ้น" ดูย้อนหลังได้ และ (เมื่อเปิดใช้งานระบบเข้ารหัสแล้ว) บันทึกซ้ำได้ */
class HistoryActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        t = UiTheme.cur(this)

        val frame = FrameLayout(this)
        frame.addView(UiTheme.bgView(this, t), FrameLayout.LayoutParams(-1, -1))
        frame.addView(View(this).apply { setBackgroundColor(Color.parseColor("#22FFFFFF")) },
            FrameLayout.LayoutParams(-1, -1))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(44), dp(16), dp(32))
        }
        col.addView(TextView(this).apply {
            text = "ประวัติการแก้ไข"; textSize = 20f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
            setPadding(0, 0, 0, dp(12))
        })

        val items = HistoryStore.list(this)
        if (items.isEmpty()) {
            col.addView(TextView(this).apply {
                text = "ยังไม่มีประวัติ กด \"เสร็จสิ้น\" ที่หน้าแก้ไขข้อความก่อน"
                textSize = 13f; setTextColor(Color.WHITE); setShadowLayer(6f, 0f, 1f, t.accentDark)
            })
        }
        val fmt = SimpleDateFormat("d MMM yyyy HH:mm", Locale("th"))
        for (h in items) {
            val card = UiTheme.cardLayout(this)
            card.addView(TextView(this).apply {
                text = fmt.format(Date(h.createdAt)); textSize = 12f; setTextColor(UiTheme.dim)
            })
            card.addView(TextView(this).apply {
                text = "แก้ไข ${h.changedCount} จุด ในไฟล์: ${h.files.joinToString(", ")}"
                textSize = 13.5f; setTextColor(UiTheme.text); typeface = Typeface.DEFAULT_BOLD
                setPadding(0, dp(2), 0, dp(10))
            })
            card.addView(UiTheme.button(this, t, "บันทึกไฟล์", primary = true) {
                val i = Intent(this, FinishFlowActivity::class.java)
                i.putExtra("fromHistory", true)
                i.putExtra("entryId", h.id)
                startActivity(i)
            })
            col.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }

        col.setPadding(col.paddingLeft, col.paddingTop, col.paddingRight, BottomNav.heightPx(this) + dp(16))
        frame.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(col) },
            FrameLayout.LayoutParams(-1, -1))
        BottomNav.attach(this, frame, t, BottomNav.Tab.HISTORY)
        setContentView(frame)
    }
}
