package com.example.concertx

/** Aturan input sesuai soal. Mengembalikan pesan error, atau null kalau valid. */
object Validator {
    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")

    fun validateLogin(username: String, password: String): String? = when {
        username.isBlank() -> "Username must be filled"
        password.isEmpty() -> "Password must be filled"
        else -> null
    }

    /** Pengecekan username unik dilakukan terpisah karena butuh database. */
    fun validateRegister(
        username: String,
        password: String,
        email: String,
        phone: String
    ): String? = when {
        username.isBlank() || password.isEmpty() || email.isBlank() || phone.isBlank() ->
            "All fields must be filled"
        password.length < 5 -> "Password must be at least 5 characters"
        !EMAIL.matches(email) -> "Email format is not valid"
        !phone.all { it in '0'..'9' } -> "Phone number must contain only digits"
        phone.length !in 10..13 -> "Phone number must be 10-13 digits"
        else -> null
    }
}
