package com.kenken.kenfps

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** หน้าเครดิตของแอป */
class CreditsActivity : Activity() {
    private fun dp(v: Int) = UiTheme.dp(this, v)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val t = UiTheme.cur(this)

        val frame = FrameLayout(this)
        frame.addView(UiTheme.bgView(this, t), FrameLayout.LayoutParams(-1, -1))
        frame.addView(View(this).apply { setBackgroundColor(Color.parseColor("#22FFFFFF")) },
            FrameLayout.LayoutParams(-1, -1))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        col.addView(TextView(this).apply {
            text = "✦"; textSize = 40f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); setShadowLayer(10f, 0f, 2f, t.accentDark)
            setPadding(0, 0, 0, dp(16))
        })

        val card = UiTheme.cardLayout(this)
        card.gravity = Gravity.CENTER

        fun line(title: String, value: String) {
            card.addView(TextView(this).apply {
                text = title; textSize = 12.5f; setTextColor(UiTheme.dim); gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
            card.addView(TextView(this).apply {
                text = value; textSize = 17f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(t.accentDark); gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(-1, -2))
        }
        line("App By", "KENKEN")
        line("Participants By", "Zstd")

        col.addView(card, LinearLayout.LayoutParams(-1, -2))

        frame.addView(ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(col, FrameLayout.LayoutParams(-1, -2))
        }, FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)
    }
}
