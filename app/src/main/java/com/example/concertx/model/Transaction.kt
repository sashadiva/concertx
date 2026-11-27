package com.example.concertx.model

data class Transaction(
    val transactionID: Int = 0,
    val userId: Int,
    val concertId: Int,
    val quantity: Int
)
