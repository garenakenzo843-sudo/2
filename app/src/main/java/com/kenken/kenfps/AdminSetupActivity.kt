package com.kenken.kenfps

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** หน้าแรกของแอดมิน: กรอก GitHub token + ตำแหน่ง repo แล้วตรวจสอบกับ GitHub จริง */
class AdminSetupActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)

    private fun field(hint: String, value: String = "") = EditText(this).apply {
        this.hint = hint; setText(value); textSize = 14f
        setTextColor(UiTheme.text); setHintTextColor(UiTheme.dim)
        setSingleLine(); inputType = InputType.TYPE_CLASS_TEXT
        background = UiTheme.box(this@AdminSetupActivity, Color.parseColor("#F2FFFFFF"), 14, UiTheme.line, 1)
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
            text = "ตั้งค่าแอดมิน"; textSize = 22f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
        })
        col.addView(TextView(this).apply {
            text = "ใส่ GitHub token และตำแหน่ง repo ที่เก็บ points.json"
            textSize = 12.5f; setTextColor(Color.WHITE); setShadowLayer(6f, 0f, 1f, t.accentDark)
            setPadding(0, dp(4), 0, dp(14))
        })

        val card = UiTheme.cardLayout(this)
        val owner = field("เจ้าของ repo (username/org)", GitHubConfig.owner(this))
        val repo = field("ชื่อ repo", GitHubConfig.repo(this))
        val branch = field("branch (ว่างไว้ = main)", GitHubConfig.branch(this))
        val path = field("path ไฟล์ (ว่างไว้ = points.json)", GitHubConfig.path(this))
        val token = field("GitHub token (github_pat_...)").apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val err = TextView(this).apply {
            textSize = 12.5f; setTextColor(Color.parseColor("#D64545")); visibility = View.GONE
            setPadding(dp(4), dp(6), dp(4), 0)
        }
        for (v in listOf(owner, repo, branch, path, token))
            card.addView(v, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        card.addView(err)

        card.addView(UiTheme.button(this, t, "ตรวจสอบและบันทึก", primary = true) {
            val o = owner.text.toString().trim()
            val r = repo.text.toString().trim()
            val br = branch.text.toString().trim().ifEmpty { "main" }
            val pa = path.text.toString().trim().ifEmpty { "points.json" }
            val tk = token.text.toString().trim()
            if (o.isEmpty() || r.isEmpty() || tk.isEmpty()) {
                err.text = "กรอกเจ้าของ repo, ชื่อ repo และ token ให้ครบ"; err.visibility = View.VISIBLE
                return@button
            }
            err.visibility = View.GONE
            Toast.makeText(this, "กำลังตรวจสอบ...", Toast.LENGTH_SHORT).show()
            Thread {
                val res = GitHubApi.testToken(o, r, tk)
                runOnUiThread {
                    if (res.ok) {
                        GitHubConfig.save(this, o, r, br, pa)
                        SecureStore.setToken(this, tk)
                        Toast.makeText(this, "เชื่อมต่อสำเร็จ", Toast.LENGTH_SHORT).show()
                        startActivity(android.content.Intent(this, AdminHomeActivity::class.java))
                        finish()
                    } else {
                        err.text = when (res.code) {
                            404 -> "ไม่พบ repo นี้ ตรวจชื่อเจ้าของ/repo อีกครั้ง"
                            401, 403 -> "Token ไม่ถูกต้องหรือไม่มีสิทธิ์เขียน repo นี้"
                            else -> "เชื่อมต่อไม่สำเร็จ (รหัส ${res.code})"
                        }
                        err.visibility = View.VISIBLE
                    }
                }
            }.start()
        })
        col.addView(card)

        frame.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(col) },
            FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)
    }
}
