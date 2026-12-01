package com.example.concertx

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import java.security.SecureRandom

/** OTP 6 angka, berlaku 3 menit, resend maksimal 3 kali per login, cooldown 30 detik. */
class OtpManager(private val context: Context) {
    companion object {
        const val EXPIRY_MS = 3 * 60 * 1000L
        const val COOLDOWN_MS = 30 * 1000L
        const val MAX_RESEND = 3
    }

    private val prefs = context.getSharedPreferences("otp", Context.MODE_PRIVATE)

    val isDebugBuild: Boolean
        get() = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    val resendCount: Int
        get() = prefs.getInt("resend_count", 0)

    fun cooldownRemaining(): Long =
        (prefs.getLong("last_resend", 0) + COOLDOWN_MS - System.currentTimeMillis())
            .coerceIn(0, COOLDOWN_MS)

    /** Dipanggil setiap login berhasil. Mengembalikan false kalau SMS gagal dikirim. */
    fun startLogin(phone: String): Boolean {
        prefs.edit().clear().apply()
        return generateAndSend(phone)
    }

    /** Mengembalikan pesan error, atau null kalau berhasil. */
    fun resend(phone: String): String? {
        if (resendCount >= MAX_RESEND) return "Resend limit reached"
        if (cooldownRemaining() > 0) return "Please wait before resending"
        if (!generateAndSend(phone) && !isDebugBuild) return "Failed to send SMS"

        prefs.edit()
            .putInt("resend_count", resendCount + 1)
            .putLong("last_resend", System.currentTimeMillis())
            .apply()
        return null
    }

    /** Mengembalikan pesan error, atau null kalau kode benar. */
    fun verify(input: String): String? {
        val code = prefs.getString("code", null)
        return when {
            input.isEmpty() -> "OTP code must be filled"
            code == null -> "OTP code is not valid"
            System.currentTimeMillis() >= prefs.getLong("expires_at", 0) -> "OTP code has expired"
            input != code -> "OTP code is not valid"
            else -> null
        }
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    /** Kode baru menggantikan kode lama. */
    private fun generateAndSend(phone: String): Boolean {
        val code = (SecureRandom().nextInt(900_000) + 100_000).toString()
        prefs.edit()
            .putString("code", code)
            .putLong("expires_at", System.currentTimeMillis() + EXPIRY_MS)
            .apply()

        // Hanya di build debug, untuk uji coba tanpa SIM
        if (isDebugBuild) Log.d("ConcertX-OTP", "Kode OTP: $code")

        return try {
            val smsManager: SmsManager =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
            smsManager.sendTextMessage(
                phone, null, "Your ConcertX OTP code is $code. Valid for 3 minutes.", null, null
            )
            true
        } catch (e: Exception) {
            Log.e("ConcertX-OTP", "SMS gagal dikirim", e)
            false
        }
    }
}
