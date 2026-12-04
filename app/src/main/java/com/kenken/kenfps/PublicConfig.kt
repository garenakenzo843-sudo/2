package com.kenken.kenfps

/** ตำแหน่ง repo สาธารณะที่เก็บ points.json ผู้ใช้ทั่วไปทุกคนอ่านจากที่เดียวกันนี้ (ไม่ต้องใช้ token)
 *  แก้ 3 ค่านี้ให้ตรงกับ repo จริงก่อน build แอปเวอร์ชันแจกใช้งาน */
object PublicConfig {
    const val OWNER = "garenakenzo843-sudo"
    const val REPO = "2"
    const val BRANCH = "main"
    const val PATH = "points.json"

    fun rawUrl(): String = "https://raw.githubusercontent.com/$OWNER/$REPO/$BRANCH/$PATH"
}
