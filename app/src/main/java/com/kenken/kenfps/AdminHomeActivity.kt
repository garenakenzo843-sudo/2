package com.kenken.kenfps

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** หน้าแรกของโหมดแอดมิน: จัดการไฟล์ภาษาที่เพิ่มไว้ + ซิงค์จุดแก้ไขกับ GitHub */
class AdminHomeActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)
    private var filesCol: LinearLayout? = null
    private var statusView: TextView? = null
    private val PICK_FILE_REQUEST = 501

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_FILE_REQUEST && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) { }
            val name = queryName(uri) ?: uri.lastPathSegment ?: "ไฟล์ไม่ทราบชื่อ"
            FileRegistry.add(this, name, uri.toString())
            renderFiles()
        }
    }

    private fun queryName(uri: Uri): String? {
        return try {
            contentResolver.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && i >= 0) c.getString(i) else null
            }
        } catch (e: Exception) { null }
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
            setPadding(dp(16), dp(44), dp(16), dp(32))
        }
        col.addView(TextView(this).apply {
            text = "แผงแอดมิน"; textSize = 24f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
        })
        col.addView(TextView(this).apply {
            text = "GitHub: ${GitHubConfig.owner(this@AdminHomeActivity)}/${GitHubConfig.repo(this@AdminHomeActivity)} (${GitHubConfig.branch(this@AdminHomeActivity)})"
            textSize = 12f; setTextColor(Color.WHITE); setShadowLayer(6f, 0f, 1f, t.accentDark)
            setPadding(0, dp(2), 0, dp(10))
        })

        // การ์ดไฟล์ภาษา
        val fileCard = UiTheme.cardLayout(this)
        fileCard.addView(TextView(this).apply {
            text = "ไฟล์ภาษาที่ถอดรหัสแล้ว"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(t.accentDark); setPadding(0, 0, 0, dp(8))
        })
        fileCard.addView(TextView(this).apply {
            text = "ไฟล์ที่กด \"อัปโหลดต้นฉบับ\" แล้ว จะถูกดึงไปใช้เข้ารหัสให้ผู้ใช้ทั่วไปอัตโนมัติ ไม่ต้องให้ผู้ใช้มีไฟล์เอง"
            textSize = 11f; setTextColor(UiTheme.dim); setPadding(0, 0, 0, dp(8))
        })
        val fc = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        filesCol = fc
        fileCard.addView(fc)
        fileCard.addView(UiTheme.button(this, t, "เพิ่มไฟล์ภาษา", primary = true) {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(i, PICK_FILE_REQUEST)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(fileCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        // การ์ดซิงค์
        val syncCard = UiTheme.cardLayout(this)
        syncCard.addView(TextView(this).apply {
            text = "ซิงค์จุดแก้ไขกับ GitHub"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(t.accentDark); setPadding(0, 0, 0, dp(8))
        })
        val sv = TextView(this).apply {
            textSize = 12.5f; setTextColor(UiTheme.text); setPadding(0, 0, 0, dp(8))
            text = "จุดแก้ไขทั้งหมด: ${PointsStore.load(this@AdminHomeActivity).size}" +
                if (PointsStore.isDirty(this@AdminHomeActivity)) " (มีการแก้ไขที่ยังไม่อัปโหลด)" else ""
        }
        statusView = sv
        syncCard.addView(sv)
        syncCard.addView(UiTheme.button(this, t, "ดึงล่าสุดจาก GitHub") { pull() },
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        syncCard.addView(UiTheme.button(this, t, "อัปโหลดขึ้น GitHub", primary = true) { push() })
        col.addView(syncCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        col.addView(UiTheme.button(this, t, "ผู้ใช้ทั้งหมด") {
            startActivity(Intent(this, AdminUsersActivity::class.java))
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        col.addView(UiTheme.button(this, t, "ออกจากโหมดแอดมิน") {
            SecureStore.clearToken(this); finish()
        })

        frame.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(col) },
            FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)
        renderFiles()
    }

    override fun onResume() {
        super.onResume()
        renderFiles()
        refreshStatus()
    }

    private fun refreshStatus() {
        statusView?.text = "จุดแก้ไขทั้งหมด: ${PointsStore.load(this).size}" +
            if (PointsStore.isDirty(this)) " (มีการแก้ไขที่ยังไม่อัปโหลด)" else " (ตรงกับ GitHub)"
    }

    private fun renderFiles() {
        val fc = filesCol ?: return
        fc.removeAllViews()
        val files = FileRegistry.list(this)
        if (files.isEmpty()) {
            fc.addView(TextView(this).apply {
                text = "ยังไม่มีไฟล์ แตะ \"เพิ่มไฟล์ภาษา\" ด้านล่าง"
                textSize = 12f; setTextColor(UiTheme.dim)
            })
        }
        for (f in files) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = UiTheme.box(this@AdminHomeActivity, UiTheme.cardSoft, 14, Color.WHITE, 1)
            }
            val top = LinearLayout(this)
            top.addView(TextView(this).apply {
                text = f.name; textSize = 13f; setTextColor(UiTheme.text)
                setOnClickListener {
                    startActivity(Intent(this@AdminHomeActivity, FileLinesActivity::class.java)
                        .putExtra("name", f.name).putExtra("uri", f.uri))
                }
            }, LinearLayout.LayoutParams(0, -2, 1f))
            top.addView(TextView(this).apply {
                text = "ลบ"; textSize = 13f; setTextColor(UiTheme.pink)
                setPadding(dp(10), 0, 0, 0)
                setOnClickListener { FileRegistry.remove(this@AdminHomeActivity, f.name); renderFiles() }
            })
            card.addView(top)
            card.addView(TextView(this).apply {
                text = if (f.sourceSha != null) "อัปโหลดต้นฉบับแล้ว" else "ยังไม่ได้อัปโหลดต้นฉบับขึ้น GitHub"
                textSize = 11f; setTextColor(if (f.sourceSha != null) t.accentDark else UiTheme.dim)
                setPadding(0, dp(4), 0, dp(6))
            })
            card.addView(UiTheme.button(this, t, if (f.sourceSha != null) "อัปเดตต้นฉบับ" else "อัปโหลดต้นฉบับ") {
                uploadSource(f.name, f.uri)
            })
            fc.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
    }

    private fun uploadSource(name: String, uriStr: String) {
        Toast.makeText(this, "กำลังอัปโหลดต้นฉบับ: $name", Toast.LENGTH_SHORT).show()
        Thread {
            val text = try {
                contentResolver.openInputStream(Uri.parse(uriStr))?.bufferedReader(Charsets.UTF_8)?.readText()
            } catch (e: Exception) { null }
            if (text == null) {
                runOnUiThread { Toast.makeText(this, "เปิดไฟล์ไม่ได้ (อาจถูกย้ายหรือลบ)", Toast.LENGTH_LONG).show() }
                return@Thread
            }
            val token = SecureStore.getToken(this)
            val owner = GitHubConfig.owner(this); val repo = GitHubConfig.repo(this); val branch = GitHubConfig.branch(this)
            val path = RemoteSourceRepo.sourcePath(name)
            val existing = GitHubApi.getFile(owner, repo, branch, path, token)
            val r = GitHubApi.putFile(owner, repo, branch, path, token, text, "update source: $name", existing?.second)
            runOnUiThread {
                if (r.ok) {
                    FileRegistry.setSourceSha(this, name, "uploaded")
                    renderFiles()
                    Toast.makeText(this, "อัปโหลดต้นฉบับสำเร็จ", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "อัปโหลดไม่สำเร็จ (รหัส ${r.code})", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun pull() {
        Toast.makeText(this, "กำลังดึงข้อมูล...", Toast.LENGTH_SHORT).show()
        Thread {
            val token = SecureStore.getToken(this)
            val r = GitHubApi.getFile(GitHubConfig.owner(this), GitHubConfig.repo(this),
                GitHubConfig.branch(this), GitHubConfig.path(this), token)
            runOnUiThread {
                if (r == null) {
                    PointsStore.setLastSha(this, null)
                    Toast.makeText(this, "ยังไม่มีไฟล์บน GitHub (จะสร้างใหม่ตอนอัปโหลด)", Toast.LENGTH_LONG).show()
                } else {
                    val (content, sha) = r
                    PointsStore.save(this, PointsStore.fromJson(content), dirty = false)
                    PointsStore.setLastSha(this, sha)
                    Toast.makeText(this, "ดึงข้อมูลล่าสุดแล้ว", Toast.LENGTH_SHORT).show()
                }
                refreshStatus()
            }
        }.start()
    }

    private fun push() {
        Toast.makeText(this, "กำลังอัปโหลด...", Toast.LENGTH_SHORT).show()
        Thread {
            val token = SecureStore.getToken(this)
            val content = PointsStore.toJson(PointsStore.load(this))
            val sha = PointsStore.lastSha(this)
            val r = GitHubApi.putFile(GitHubConfig.owner(this), GitHubConfig.repo(this),
                GitHubConfig.branch(this), GitHubConfig.path(this), token,
                content, "update points.json", sha)
            runOnUiThread {
                if (r.ok) {
                    PointsStore.save(this, PointsStore.load(this), dirty = false)
                    Toast.makeText(this, "อัปโหลดสำเร็จ ผู้ใช้จะเห็นภายในไม่กี่นาที", Toast.LENGTH_LONG).show()
                    pull()
                } else if (r.code == 409 || r.code == 422) {
                    Toast.makeText(this, "มีคนอื่นแก้ก่อนหน้านี้ กด \"ดึงล่าสุด\" แล้วลองใหม่", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "อัปโหลดไม่สำเร็จ (รหัส ${r.code})", Toast.LENGTH_LONG).show()
                }
                refreshStatus()
            }
        }.start()
    }
}
