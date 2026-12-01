package com.example.concertx

data class User(
    val id: Int = 0,
    val email: String,
    val username: String,
    val phoneNumber: String,
    val password: String
)

data class Concert(
    val id: Int,
    val title: String,
    val artist: String,
    val venue: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val date: String,
    val price: Int,
    val image: String,
    val description: String,
    val stock: Int
)

data class Transaction(
    val id: Int = 0,
    val userId: Int,
    val concertId: Int,
    val quantity: Int
)
