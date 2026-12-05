package com.kenken.kenfps

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** ผู้ใช้แก้ชื่อที่แสดงและรูปโปรไฟล์ของตัวเอง (ไม่มีข้อจำกัดเนื้อหา นอกจากต้องเป็นไฟล์รูปและถูกย่อให้เล็กพอ) */
class ProfileActivity : Activity() {
    private lateinit var t: UiTheme.T
    private fun dp(v: Int) = UiTheme.dp(this, v)
    private var photoBase64: String? = null
    private var preview: ImageView? = null
    private var nameField: EditText? = null
    private val PICK_IMAGE_REQUEST = 701

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            val b64 = ImageUtil.toSmallJpegBase64(this, uri)
            if (b64 == null) { Toast.makeText(this, "ไฟล์นี้ไม่ใช่รูปภาพที่อ่านได้", Toast.LENGTH_SHORT).show(); return }
            photoBase64 = b64
            preview?.setImageBitmap(ImageUtil.decode(b64))
        }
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
            text = "โปรไฟล์ของฉัน"; textSize = 22f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 2f, t.accentDark)
            setPadding(0, 0, 0, dp(16))
        })

        val card = UiTheme.cardLayout(this)
        val img = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(UiTheme.cardSoft) }
            clipToOutline = true
            outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(v: View, o: android.graphics.Outline) { o.setOval(0, 0, v.width, v.height) }
            }
        }
        preview = img
        card.addView(img, LinearLayout.LayoutParams(dp(96), dp(96)).apply {
            gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(10)
        })
        card.addView(UiTheme.button(this, t, "เปลี่ยนรูปโปรไฟล์", primary = true) {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"
            }
            startActivityForResult(i, PICK_IMAGE_REQUEST)
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        val name = EditText(this).apply {
            hint = "ชื่อที่แสดง"
            setText(Session.username(this@ProfileActivity))
            textSize = 14f; setTextColor(UiTheme.text); setHintTextColor(UiTheme.dim)
            setSingleLine(); inputType = InputType.TYPE_CLASS_TEXT
            background = UiTheme.box(this@ProfileActivity, Color.parseColor("#F2FFFFFF"), 14, UiTheme.line, 1)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        nameField = name
        card.addView(name, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        card.addView(UiTheme.button(this, t, "บันทึก", primary = true) {
            val displayName = name.text.toString().trim().ifEmpty { Session.username(this) }
            AuthRepo.updateProfile(Session.username(this), displayName, photoBase64) { ok, msg ->
                runOnUiThread {
                    Toast.makeText(this, if (ok) "บันทึกโปรไฟล์แล้ว" else "บันทึกไม่สำเร็จ: $msg",
                        if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
                }
            }
        })
        col.addView(card)

        col.setPadding(col.paddingLeft, col.paddingTop, col.paddingRight, BottomNav.heightPx(this) + dp(16))
        frame.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(col) },
            FrameLayout.LayoutParams(-1, -1))
        BottomNav.attach(this, frame, t, BottomNav.Tab.PROFILE)
        setContentView(frame)

        // โหลดโปรไฟล์ที่เคยบันทึกไว้มาแสดง (ชื่อ + รูป) แทนที่จะโชว์เป็นค่าว่างทุกครั้งที่เปิดหน้านี้
        AuthRepo.getMyProfile(Session.username(this)) { displayName, savedPhoto ->
            runOnUiThread {
                if (photoBase64 == null) {
                    nameField?.setText(displayName)
                    if (savedPhoto != null) preview?.setImageBitmap(ImageUtil.decode(savedPhoto))
                }
            }
        }
    }
}
