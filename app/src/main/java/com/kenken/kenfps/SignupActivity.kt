package com.kenken.kenfps

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class SignupActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)

    private fun field(hint: String, password: Boolean = false) = EditText(this).apply {
        this.hint = hint
        textSize = 14f
        setTextColor(UiTheme.text)
        setHintTextColor(UiTheme.dim)
        setSingleLine()
        inputType = if (password) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    else InputType.TYPE_CLASS_TEXT
        background = UiTheme.box(this@SignupActivity, Color.parseColor("#F2FFFFFF"), 14, UiTheme.line, 1)
        setPadding(dp(14), dp(12), dp(14), dp(12))
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        t = UiTheme.cur(this)

        val frame = FrameLayout(this)
        frame.addView(UiTheme.bgView(this, t), FrameLayout.LayoutParams(-1, -1))
        frame.addView(View(this).apply { setBackgroundColor(Color.parseColor("#22FFFFFF")) },
            FrameLayout.LayoutParams(-1, -1))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(60), dp(20), dp(32))
        }
        col.addView(TextView(this).apply {
            text = "สมัครบัญชี"; textSize = 24f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
            setPadding(0, 0, 0, dp(16))
        })

        val card = UiTheme.cardLayout(this)
        val user = field("ชื่อผู้ใช้ (3-20 ตัว, a-z 0-9 _)")
        val pass = field("รหัสผ่าน", password = true)
        val pass2 = field("ยืนยันรหัสผ่าน", password = true)
        val err = TextView(this).apply {
            textSize = 12.5f; setTextColor(Color.parseColor("#D64545")); visibility = View.GONE
            setPadding(dp(4), dp(6), dp(4), 0)
        }
        card.addView(user, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        card.addView(pass, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        card.addView(pass2, LinearLayout.LayoutParams(-1, -2))
        card.addView(err)
        card.addView(TextView(this).apply {
            text = "รหัสผ่าน: อย่างน้อย 8 ตัว มีพิมพ์ใหญ่ 1 ตัว พิมพ์เล็ก 1 ตัว และอักขระพิเศษ (_ - / ! @ # ฯลฯ) อย่างน้อย 1 ตัว"
            textSize = 11f; setTextColor(UiTheme.dim); setPadding(dp(4), dp(6), 0, 0)
        })

        val signupBtn = UiTheme.button(this, t, "สมัครบัญชี", primary = true) {
            val u = user.text.toString().trim()
            val p = pass.text.toString()
            val p2 = pass2.text.toString()
            val uErr = AuthRepo.usernameError(u)
            val pErr = AuthRepo.passwordError(p)
            val msg = when {
                uErr != null -> uErr
                pErr != null -> pErr
                p != p2 -> "รหัสผ่านทั้งสองช่องไม่ตรงกัน"
                else -> null
            }
            if (msg != null) { err.text = msg; err.visibility = View.VISIBLE; return@button }
            err.visibility = View.GONE
            AuthRepo.signUp(u, p) { ok, m ->
                runOnUiThread {
                    if (ok) {
                        Session.login(this, u)
                        startActivity(Intent(this, MainActivity::class.java)); finish()
                    } else { err.text = m ?: "สมัครไม่สำเร็จ"; err.visibility = View.VISIBLE }
                }
            }
        }
        card.addView(signupBtn, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        col.addView(card)

        col.addView(TextView(this).apply {
            text = "มีบัญชีแล้ว? เข้าสู่ระบบ"; textSize = 13f; setTextColor(Color.WHITE)
            setShadowLayer(5f, 0f, 1f, t.accentDark)
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, 0)
            setOnClickListener { finish() }
        })

        frame.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(col) },
            FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)
    }
}
