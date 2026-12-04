package com.kenken.kenfps

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** เก็บ GitHub token แบบเข้ารหัสด้วย Android Keystore (ไม่ใช่ plain text) */
object SecureStore {
    private fun prefs(c: Context) = try {
        val key = MasterKey.Builder(c.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            c.applicationContext, "secure_admin", key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) { null }

    fun getToken(c: Context): String = prefs(c)?.getString("gh_token", "") ?: ""
    fun setToken(c: Context, token: String) { prefs(c)?.edit()?.putString("gh_token", token)?.apply() }
    fun clearToken(c: Context) { prefs(c)?.edit()?.remove("gh_token")?.apply() }
    fun hasToken(c: Context) = getToken(c).isNotEmpty()
}
