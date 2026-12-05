package com.kenken.kenfps

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** แถบเมนูด้านล่าง ใช้ร่วมกันในหน้าหลัก/โปรไฟล์/แก้ไขข้อความ/ประวัติ */
object BottomNav {
    enum class Tab { HOME, EDIT, HISTORY, PROFILE }

    private data class Item(val tab: Tab, val icon: String, val label: String, val cls: Class<out Activity>)

    private val items = listOf(
        Item(Tab.HOME, "", "หน้าแรก", MainActivity::class.java),
        Item(Tab.EDIT, "", "แก้ไขข้อความ", UserPointsActivity::class.java),
        Item(Tab.HISTORY, "", "ประวัติ", HistoryActivity::class.java),
        Item(Tab.PROFILE, "", "โปรไฟล์", ProfileActivity::class.java)
    )

    /** เพิ่มแถบเมนูไว้ที่ก้นจอของ frame (ต้องเป็น FrameLayout นอกสุดของหน้านั้น) */
    fun attach(activity: Activity, frame: FrameLayout, t: UiTheme.T, active: Tab) {
        fun dp(v: Int) = UiTheme.dp(activity, v)
        val bar = LinearLayout(activity).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F2FFFFFF"))
                cornerRadii = floatArrayOf(dp(20).toFloat(), dp(20).toFloat(), dp(20).toFloat(), dp(20).toFloat(), 0f, 0f, 0f, 0f)
                setStroke(dp(2), Color.WHITE)
            }
            setPadding(dp(6), dp(16), dp(6), dp(20))
        }
        for (item in items) {
            val on = item.tab == active
            val col = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, dp(6))
                setOnClickListener {
                    if (!on) {
                        val i = Intent(activity, item.cls)
                        i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        activity.startActivity(i)
                        activity.finish()
                        // ครอสเฟดแทนการสไลด์หน้าแบบปกติ ให้รู้สึกลื่นไหลขึ้นตอนสลับแท็บ
                        activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                    }
                }
            }
            UiTheme.pressable(col)
            if (item.icon.isNotEmpty()) {
                col.addView(TextView(activity).apply {
                    text = item.icon; textSize = 24f; gravity = Gravity.CENTER
                    alpha = if (on) 1f else 0.55f
                })
            }
            col.addView(TextView(activity).apply {
                text = item.label; textSize = 14f; gravity = Gravity.CENTER
                typeface = if (on) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (on) t.accentDark else UiTheme.dim)
            })
            bar.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        }
        frame.addView(bar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
    }

    /** ความสูงโดยประมาณของแถบ ใช้กันเนื้อหาข้างบนไม่ให้โดนบัง */
    fun heightPx(activity: Activity) = UiTheme.dp(activity, 92)
}
