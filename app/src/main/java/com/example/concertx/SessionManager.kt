package com.example.concertx

import android.content.Context

/** Menyimpan UserID yang sedang login (dibuat setelah OTP benar). */
class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    /** -1 kalau belum login. */
    val userId: Int
        get() = prefs.getInt("user_id", -1)

    fun startSession(userId: Int) {
        prefs.edit().putInt("user_id", userId).apply()
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
