package com.example.concertx.model

data class TransactionItem(
    val transactionID: Int,
    val userId: Int,
    val concertId: Int,
    val quantity: Int,
    val concertTitle: String,
    val artist: String,
    val venue: String,
    val city: String,
    val date: String,
    val image: String,
    val price: Int
) {
    val totalPrice: Int
        get() = price * quantity
}