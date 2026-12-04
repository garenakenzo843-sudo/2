package com.kenken.kenfps

import com.google.firebase.firestore.FirebaseFirestore
import java.security.SecureRandom
import java.security.spec.KeySpec
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** ระบบสมัคร/ล็อกอินด้วยชื่อผู้ใช้+รหัสผ่านเอง เก็บใน Firestore
 *  รหัสผ่านไม่เก็บตรงๆ ใช้ PBKDF2 (salt สุ่มต่อบัญชี + วนรอบเข้ารหัสจำนวนมาก) ก่อนบันทึก */
object AuthRepo {
    private fun db() = FirebaseFirestore.getInstance()
    private fun col() = db().collection("users")

    private const val ITER = 120_000
    private const val KEY_LEN = 256

    private fun hash(password: String, saltHex: String): String {
        val salt = hexToBytes(saltHex)
        val spec: KeySpec = PBEKeySpec(password.toCharArray(), salt, ITER, KEY_LEN)
        val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return bytesToHex(f.generateSecret(spec).encoded)
    }

    private fun randomSaltHex(): String {
        val b = ByteArray(16); SecureRandom().nextBytes(b); return bytesToHex(b)
    }

    private fun bytesToHex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun hexToBytes(s: String) = ByteArray(s.length / 2) { ((Character.digit(s[it*2],16) shl 4) + Character.digit(s[it*2+1],16)).toByte() }

    fun usernameError(u: String): String? {
        if (u.length < 3 || u.length > 20) return "ชื่อผู้ใช้ต้องมี 3-20 ตัวอักษร"
        if (!u.matches(Regex("^[A-Za-z0-9_]+$"))) return "ใช้ได้เฉพาะตัวอักษรอังกฤษ ตัวเลข และ _"
        return null
    }

    /** ต้องมีตัวพิมพ์ใหญ่ 1 ตัว พิมพ์เล็ก 1 ตัว และอักขระพิเศษ 1 ตัว อย่างน้อย 8 ตัวอักษร */
    fun passwordError(p: String): String? {
        if (p.length < 8) return "รหัสผ่านต้องมีอย่างน้อย 8 ตัวอักษร"
        if (!p.any { it.isUpperCase() }) return "ต้องมีตัวพิมพ์ใหญ่อย่างน้อย 1 ตัว"
        if (!p.any { it.isLowerCase() }) return "ต้องมีตัวพิมพ์เล็กอย่างน้อย 1 ตัว"
        if (!p.any { it in "_-/!@#\$%^&*.,?" }) return "ต้องมีอักขระพิเศษ เช่น _ - / ! @ # อย่างน้อย 1 ตัว"
        return null
    }

    fun signUp(username: String, password: String, onResult: (Boolean, String?) -> Unit) {
        val id = username.lowercase()
        col().document(id).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) { onResult(false, "ชื่อผู้ใช้นี้มีคนใช้แล้ว"); return@addOnSuccessListener }
                val salt = randomSaltHex()
                val data = hashMapOf(
                    "username" to username,
                    "salt" to salt,
                    "passwordHash" to hash(password, salt),
                    "displayName" to username,
                    "photoUrl" to "",
                    "online" to false,
                    "lastSeen" to System.currentTimeMillis(),
                    "createdAt" to System.currentTimeMillis()
                )
                col().document(id).set(data)
                    .addOnSuccessListener { onResult(true, null) }
                    .addOnFailureListener { onResult(false, "สมัครไม่สำเร็จ: ${it.message}") }
            }
            .addOnFailureListener { onResult(false, "เชื่อมต่อไม่สำเร็จ: ${it.message}") }
    }

    fun login(username: String, password: String, onResult: (Boolean, String?) -> Unit) {
        val id = username.lowercase()
        col().document(id).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) { onResult(false, "บัญชีนี้ไม่มีอยู่ในระบบ โปรดสมัครบัญชีก่อน"); return@addOnSuccessListener }
                val salt = doc.getString("salt") ?: ""
                val stored = doc.getString("passwordHash") ?: ""
                if (hash(password, salt) == stored) {
                    col().document(id).update("online", true, "lastSeen", System.currentTimeMillis())
                    onResult(true, null)
                } else onResult(false, "รหัสผ่านไม่ถูกต้อง")
            }
            .addOnFailureListener { onResult(false, "เชื่อมต่อไม่สำเร็จ: ${it.message}") }
    }

    fun setOnline(username: String, online: Boolean) {
        if (username.isEmpty()) return
        col().document(username.lowercase())
            .update("online", online, "lastSeen", System.currentTimeMillis())
    }
}
