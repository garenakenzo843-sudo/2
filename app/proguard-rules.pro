# เก็บชื่อคลาสของ data class ที่ยังต้องอ้างอิงจาก org.json ด้วยชื่อฟิลด์ตรงๆ (กันเผื่อ R8 บุกหนักเกินไป)
-keep class com.kenken.kenfps.Point { *; }
-keep class com.kenken.kenfps.HistoryEntry { *; }
-keep class com.kenken.kenfps.UserInfo { *; }

# zstd-jni โหลดไลบรารี native ผ่าน JNI ต้องกันไม่ให้ R8 ตัดเมธอด native ทิ้ง
-keepclasseswithmembernames class com.github.luben.zstd.** { native <methods>; }
-keep class com.github.luben.zstd.** { *; }
-dontwarn com.github.luben.zstd.**

# Shizuku ใช้ reflection เรียก service ภายในระบบ
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
