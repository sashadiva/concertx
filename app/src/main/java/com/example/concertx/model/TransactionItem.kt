package com.example.concertx.model

data class TransactionItem(
    val transactionID: Int,
    val userId: Int,
    val concertId: Int,
    val quantity: Int,
    val concertTitle: String,
    val venue: String,
    val date: String,
    val image: String
)