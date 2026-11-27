package com.example.concertx.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object{
        private const val DATABASE_NAME = "concertx.db"
        private const val DATABASE_VERSION = 1

        //Tables
        private const val TABLE_USERS = "Users"
        private const val TABLE_TRANSACTION = "Transaction"
        private const val TABLE_CONCERTS = "Concerts"

        //Columns
        private const val COL_USER_ID = "UserID"

        private const val COL_EMAIL = "Email"
        private const val COL_USERNAME = "Username"
        private const val COL_PHONE_NUMBER = "PhoneNumber"
        private const val COL_PASSWORD = "Password"

        private const val COL_TRANSACTION_ID = "TransactionID"
        private const val COL_TRANS_USER_ID = "UserId"
        private const val COL_TRANS_CONCERT_ID = "ConcertId"
        private const val COL_QUANTITY = "Quantity"

        private const val COL_CONCERT_ID = "ConcertID"
        private const val COL_TITLE = "Title"
        private const val COL_ARTIST = "Artist"
        private const val COL_VENUE = "Venue"
        private const val COL_CITY = "City"
        private const val COL_LATITUDE = "Latitude"
        private const val COL_LONGITUDE = "Longitude"
        private const val COL_DATE = "Date"
        private const val COL_PRICE = "Price"
        private const val COL_IMAGE = "Image"
        private const val COL_DESCRIPTION = "Description"
        private const val COL_STOCK = "Stock"
    }

    override fun onCreate(db: SQLiteDatabase?) {
        TODO("Not yet implemented")

    }

    override fun onUpgrade(
        db: SQLiteDatabase?,
        oldVersion: Int,
        newVersion: Int
    ) {
        TODO("Not yet implemented")
    }

}