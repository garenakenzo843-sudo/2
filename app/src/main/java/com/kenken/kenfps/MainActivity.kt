package com.kenken.kenfps

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import android.widget.TextView

class MainActivity : Activity() {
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
        val cards = ArrayList<View>()

        var tapCount = 0
        var lastTap = 0L
        col.addView(TextView(this).apply {
            text = "✦ KENFPS"; textSize = 28f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
            setOnClickListener {
                val now = System.currentTimeMillis()
                if (now - lastTap > 1500) tapCount = 0
                lastTap = now
                tapCount++
                if (tapCount in 5..6) Toast.makeText(this@MainActivity, "อีก ${7 - tapCount} ครั้งเพื่อเข้าสู่โหมดแอดมิน", Toast.LENGTH_SHORT).show()
                if (tapCount >= 7) {
                    tapCount = 0
                    val target = if (SecureStore.hasToken(this@MainActivity)) AdminHomeActivity::class.java else AdminSetupActivity::class.java
                    startActivity(Intent(this@MainActivity, target))
                }
            }
        })
        col.addView(TextView(this).apply {
            text = "เข้าสู่ระบบในชื่อ: ${Session.username(this@MainActivity)}"
            textSize = 13f; setTextColor(Color.WHITE); setShadowLayer(6f, 0f, 1f, t.accentDark)
            setPadding(0, dp(2), 0, dp(4))
        })

        val actions = UiTheme.cardLayout(this)
        actions.addView(UiTheme.button(this, t, "✏️ แก้ไขข้อความ", primary = true) {
            startActivity(Intent(this, UserPointsActivity::class.java))
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        actions.addView(UiTheme.button(this, t, "🕑 ประวัติการแก้ไข") {
            startActivity(Intent(this, HistoryActivity::class.java))
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        actions.addView(UiTheme.button(this, t, "👤 โปรไฟล์ของฉัน") {
            startActivity(Intent(this, ProfileActivity::class.java))
        })
        col.addView(actions, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        cards.add(actions)

        val account = UiTheme.cardLayout(this)
        account.addView(UiTheme.button(this, t, "ออกจากระบบ") {
            Session.logout(this)
            startActivity(Intent(this, PrivilegeCheckActivity::class.java))
            finish()
        })
        col.addView(account, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        cards.add(account)

        col.addView(TextView(this).apply {
            text = "เครดิต"; textSize = 12f; setTextColor(Color.WHITE)
            setShadowLayer(5f, 0f, 1f, t.accentDark)
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, 0)
            setOnClickListener { startActivity(Intent(this@MainActivity, CreditsActivity::class.java)) }
        })

        frame.addView(ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(col)
        }, FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)

        cards.forEachIndexed { i, v ->
            v.alpha = 0f
            v.translationY = dp(28).toFloat()
            v.animate().alpha(1f).translationY(0f).setDuration(420)
                .setStartDelay(70L * i + 80).setInterpolator(DecelerateInterpolator(1.7f)).start()
        }
    }

    override fun onResume() {
        super.onResume()
        AuthRepo.setOnline(Session.username(this), true)
    }

    override fun onPause() {
        AuthRepo.setOnline(Session.username(this), false)
        super.onPause()
    }
}
