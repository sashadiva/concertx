package com.example.concertx

import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Password tidak disimpan polos. Isi kolom Password: "salt:hash". */
object PasswordHasher {
    fun hash(password: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        return "$salt:${derive(password, salt)}"
    }

    fun verify(password: String, stored: String): Boolean {
        val salt = stored.substringBefore(':')
        return derive(password, salt) == stored.substringAfter(':')
    }

    private fun derive(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), salt.toByteArray(), 10_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(spec).encoded.toHex()
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}
