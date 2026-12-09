package com.example.concertx

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.model.User

class RegisterActivity : AppCompatActivity() {
    private lateinit var db: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        applyInsets(findViewById<View>(R.id.root))
        db = DatabaseHelper(this)

        findViewById<Button>(R.id.btnRegister).setOnClickListener { register() }
        // kembali ke Login
        findViewById<TextView>(R.id.tvLogin).setOnClickListener { finish() }
    }

    private fun register() {
        val username = textOf(R.id.etUsername).trim()
        val password = textOf(R.id.etPassword)
        val email = textOf(R.id.etEmail).trim()
        val phone = textOf(R.id.etPhone).trim()

        val error = Validator.validateRegister(username, password, email, phone)
        if (error != null) {
            toast(error)
            return
        }
        if (db.getUserByUsername(username) != null) {
            toast("Username is already registered")
            return
        }

        val user = User(
            email = email,
            username = username,
            phoneNumber = phone,
            password = PasswordHasher.hash(password)
        )
        if (db.insertUser(user) == -1L) {
            toast("Registration failed")
            return
        }

        toast("Registration successful")
        finish()
    }

    private fun textOf(id: Int) = findViewById<EditText>(id).text.toString()
}
