package com.example.concertx

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.concertx.database.DatabaseHelper

class LoginActivity : AppCompatActivity() {
    private lateinit var db: DatabaseHelper




    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText

    private val smsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) login()
            else toast("SMS permission is required to send the OTP code")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = DatabaseHelper(this)

        // Session masih ada: langsung ke Home
        if (db.getUserById(SessionManager(this).userId) != null) {
            openAsNewRoot(HomeActivity::class.java)
            return
        }

        setContentView(R.layout.activity_login)
        applyInsets(findViewById<View>(R.id.root))

        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)

        findViewById<Button>(R.id.btnLogin).setOnClickListener { login() }
        findViewById<TextView>(R.id.tvRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun login() {
        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString()

        val error = Validator.validateLogin(username, password)
        if (error != null) {
            toast(error)
            return
        }

        val user = db.getUserByUsername(username)
        if (user == null || !PasswordHasher.verify(password, user.password)) {
            toast("Username or password is not registered")
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            smsPermission.launch(Manifest.permission.SEND_SMS)
            return
        }

        val otpManager = OtpManager(this)
        if (!otpManager.startLogin(user.phoneNumber)) {
            toast("Failed to send SMS")
            if (!otpManager.isDebugBuild) return
        }

        etPassword.text.clear()
        startActivity(
            Intent(this, OtpActivity::class.java).putExtra(OtpActivity.EXTRA_USER_ID, user.userID)
        )
    }
}
