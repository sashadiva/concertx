package com.example.concertx

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.concertx.database.DatabaseHelper

class OtpActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_USER_ID = "user_id"
    }

    private lateinit var otpManager: OtpManager
    private lateinit var etOtp: EditText
    private lateinit var tvResend: TextView
    private var cooldownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val userId = intent.getIntExtra(EXTRA_USER_ID, -1)
        val user = DatabaseHelper(this).getUserById(userId)
        if (user == null) {
            finish()
            return
        }

        setContentView(R.layout.activity_otp)
        applyInsets(findViewById<View>(R.id.root))
        otpManager = OtpManager(this)
        etOtp = findViewById(R.id.etOtp)
        tvResend = findViewById(R.id.tvResend)

        findViewById<TextView>(R.id.tvPhone).text =
            "Enter the 6-digit code sent to ${user.phoneNumber}"

        findViewById<TextView>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<Button>(R.id.btnVerify).setOnClickListener {
            val error = otpManager.verify(etOtp.text.toString().trim())
            if (error != null) {
                toast(error)
            } else {
                otpManager.clear()
                SessionManager(this).startSession(user.userID)
                openAsNewRoot(HomeActivity::class.java)
            }
        }

        tvResend.setOnClickListener { resend(user.phoneNumber) }
        updateResendState()
    }

    private fun resend(phone: String) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            toast("SMS per mission is required")
            return
        }
        val error = otpManager.resend(phone)
        if (error != null) {
            toast(error)
        } else {
            etOtp.text.clear()
            toast("A new OTP code has been sent")
        }
        updateResendState()
    }

    private fun updateResendState() {
        cooldownTimer?.cancel()
        val wait = otpManager.cooldownRemaining()
        val left = OtpManager.MAX_RESEND - otpManager.resendCount

        when {
            left <= 0 -> setResend(false, "Resend limit reached")
            wait > 0 -> {
                cooldownTimer = object : CountDownTimer(wait, 500) {
                    override fun onTick(millisUntilFinished: Long) {
                        setResend(false, "Resend Code (${(millisUntilFinished + 999) / 1000}s)")
                    }

                    override fun onFinish() = updateResendState()
                }.start()
            }
            else -> setResend(true, "Resend Code ($left left)")
        }
    }

    private fun setResend(enabled: Boolean, label: String) {
        tvResend.isEnabled = enabled
        tvResend.alpha = if (enabled) 1f else 0.5f
        tvResend.text = label
    }

    override fun onDestroy() {
        cooldownTimer?.cancel()
        super.onDestroy()
    }
}
