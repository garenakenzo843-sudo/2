plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}
android {
    namespace = "com.kenken.kenfps"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.kenken.kenfps"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }

    buildTypes {
        getByName("debug") {
            // ไว้ทดสอบระหว่างพัฒนา build.yml สั่ง assembleDebug ได้เลย ไม่ต้องรอ obfuscate
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // เซ็นด้วยคีย์ debug ไปก่อน เพื่อให้ build.yml ของ GitHub Actions ได้ไฟล์ APK ที่ติดตั้งได้ทันที
            // โดยไม่ต้องสร้าง/เก็บคีย์เซ็นแยก (เหมาะกับการใช้งานภายใน ไม่ใช่เผยแพร่ผ่าน Play Store)
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    implementation(platform("com.google.firebase:firebase-bom:33.1.2"))
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("com.github.luben:zstd-jni:1.5.6-3")
    implementation("androidx.documentfile:documentfile:1.0.1")
}
