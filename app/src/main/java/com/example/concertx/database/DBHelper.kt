package com.example.concertx.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.concertx.model.Concert
import com.example.concertx.model.User
import androidx.core.database.sqlite.transaction
import com.example.concertx.model.TransactionItem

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
        val createUsersTable = """
            CREATE TABLE $TABLE_USERS(
            $COL_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            $COL_EMAIL TEXT,
            $COL_USERNAME TEXT UNIQUE,
            $COL_PHONE_NUMBER TEXT,
            $COL_PASSWORD TEXT
            )
        """.trimIndent()


        val createConcertsTable = """
            CREATE TABLE $TABLE_CONCERTS(
            $COL_CONCERT_ID INTEGER PRIMARY KEY,
            $COL_TITLE TEXT,
            $COL_ARTIST TEXT,
            $COL_VENUE TEXT,
            $COL_CITY TEXT,
            $COL_LATITUDE REAL,
            $COL_LONGITUDE REAL,
            $COL_DATE TEXT,
            $COL_PRICE INTEGER,
            $COL_IMAGE TEXT,
            $COL_DESCRIPTION TEXT,
            $COL_STOCK INTEGER
            
            )
        """.trimIndent()

        val createTransactionTable = """
            CREATE TABLE [$TABLE_TRANSACTION](
            $COL_TRANSACTION_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            $COL_TRANS_USER_ID INTEGER REFERENCES $TABLE_USERS($COL_USER_ID),
            $COL_TRANS_CONCERT_ID INTEGER REFERENCES $TABLE_CONCERTS($COL_CONCERT_ID),
            $COL_QUANTITY INTEGER
            )
        """.trimIndent()

        db?.execSQL(createUsersTable)
        db?.execSQL(createConcertsTable)
        db?.execSQL(createTransactionTable)

    }

    override fun onUpgrade(
        db: SQLiteDatabase?,
        oldVersion: Int,
        newVersion: Int
    ) {
        db?.execSQL("DROP TABLE IF EXISTS [$TABLE_TRANSACTION]")
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_CONCERTS")
        onCreate(db)
    }

    //User Functions
    fun registerUser(user: User): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_EMAIL, user.email)
            put(COL_USERNAME, user.username)
            put(COL_PHONE_NUMBER, user.phoneNumber)
            put(COL_PASSWORD, user.password)
        }

        return db.insert(TABLE_USERS, null, values)

    }

    fun loginUser(username: String, password: String): User? {
        val db = readableDatabase
        val query = """
            SELECT * FROM $TABLE_USERS 
            WHERE $COL_USERNAME = ? 
                  AND $COL_PASSWORD = ?
        """.trimIndent()

        db.rawQuery(query, arrayOf(username, password)).use { cursor ->
            return if (cursor.moveToFirst()) {
                User(
                    userID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                    email = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)),
                    username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                    phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow(COL_PHONE_NUMBER)),
                    password = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD))
                )
            } else {
                null
            }
        }
    }

    fun findUserByID(id: Int): User?{
        val db = readableDatabase
        val query = "SELECT * FROM $TABLE_USERS WHERE $COL_USER_ID = ?"

        db.rawQuery(query, arrayOf(id.toString())).use { cursor ->
            return if (cursor.moveToFirst()){
                User(
                    userID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                    email = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)),
                    username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                    phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow(COL_PHONE_NUMBER)),
                    password = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD))
                )
            }
            else{
                null
            }
        }
    }

    fun isUsernameTaken(username: String): Boolean{
        val db = readableDatabase
        val query = """
            SELECT $COL_USER_ID 
            FROM $TABLE_USERS 
            WHERE $COL_USERNAME = ?
        """.trimIndent()

        db.rawQuery(query, arrayOf(username)).use { cursor ->
            return cursor.moveToFirst()
        }

    }

    //Concert Functions
    fun getAllConcerts(): List<Concert>{
        val concertList = mutableListOf<Concert>()
        val db = readableDatabase
        val query = """
            SELECT * FROM $TABLE_CONCERTS
        """.trimIndent()

        db.rawQuery(query, null).use { cursor ->
            while (cursor.moveToNext()){
                val concert = Concert(
                    concertID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_CONCERT_ID)),
                    title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
                    artist = cursor.getString(cursor.getColumnIndexOrThrow(COL_ARTIST)),
                    venue = cursor.getString(cursor.getColumnIndexOrThrow(COL_VENUE)),
                    city = cursor.getString(cursor.getColumnIndexOrThrow(COL_CITY)),
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE)),
                    date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                    price = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PRICE)),
                    image = cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE)),
                    description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)),
                    stock = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STOCK))
                )
                concertList.add(concert)
            }
        }
        return concertList
    }

    fun insertConcertsIfEmpty(concerts: List<Concert>){
        val db = writableDatabase
        val query = """
            SELECT COUNT(*) FROM $TABLE_CONCERTS   
        """.trimIndent()

        db.rawQuery(query, null).use { cursor ->
            if(cursor.moveToFirst() && cursor.getInt(0) > 0){
                return
            }
        }
        db.transaction {
            for (concert in concerts) {
                val values = ContentValues().apply {
                    put(COL_CONCERT_ID, concert.concertID)
                    put(COL_TITLE, concert.title)
                    put(COL_ARTIST, concert.artist)
                    put(COL_VENUE, concert.venue)
                    put(COL_CITY, concert.city)
                    put(COL_LATITUDE, concert.latitude)
                    put(COL_LONGITUDE, concert.longitude)
                    put(COL_DATE, concert.date)
                    put(COL_PRICE, concert.price)
                    put(COL_IMAGE, concert.image)
                    put(COL_DESCRIPTION, concert.description)
                    put(COL_STOCK, concert.stock)
                }

                insert(TABLE_CONCERTS, null, values)
            }

        }

    }

    fun searchConcert(keyword: String): List<Concert>{
        val concertList = mutableListOf<Concert>()
        val db = readableDatabase
        val query = """
            SELECT * FROM $TABLE_CONCERTS 
            WHERE $COL_TITLE LIKE ?
               OR $COL_CITY LIKE ?
               OR $COL_ARTIST LIKE ?
               OR $COL_VENUE LIKE ?
        """.trimIndent()

        val pattern = "%${keyword.trim()}%"

        db.rawQuery(query, arrayOf(pattern, pattern, pattern, pattern)).use { cursor ->
            while (cursor.moveToNext()) {
                val concert = Concert(
                    concertID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_CONCERT_ID)),
                    title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
                    artist = cursor.getString(cursor.getColumnIndexOrThrow(COL_ARTIST)),
                    venue = cursor.getString(cursor.getColumnIndexOrThrow(COL_VENUE)),
                    city = cursor.getString(cursor.getColumnIndexOrThrow(COL_CITY)),
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE)),
                    date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                    price = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PRICE)),
                    image = cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE)),
                    description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)),
                    stock = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STOCK))
                )
                concertList.add(concert)
            }
        }

        return concertList
    }

    fun getConcertByID(id: Int): Concert?{
        val db = readableDatabase
        val query = """
            SELECT * FROM $TABLE_CONCERTS WHERE $COL_CONCERT_ID = ?
        """.trimIndent()

        db.rawQuery(query, arrayOf(id.toString())).use { cursor ->
            return if(cursor.moveToFirst()){
                Concert(
                    concertID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_CONCERT_ID)),
                    title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
                    artist = cursor.getString(cursor.getColumnIndexOrThrow(COL_ARTIST)),
                    venue = cursor.getString(cursor.getColumnIndexOrThrow(COL_VENUE)),
                    city = cursor.getString(cursor.getColumnIndexOrThrow(COL_CITY)),
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE)),
                    date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                    price = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PRICE)),
                    image = cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE)),
                    description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)),
                    stock = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STOCK)),
                )
            }
            else{
                null
            }
        }
    }


    //Transaction Functions
    fun buyTicket(userID: Int, concertID: Int, quantity: Int): Boolean{
        if (quantity <= 0) return false

        val db = writableDatabase
        db.beginTransaction()

        try{
            val query = """
            SELECT $COL_STOCK FROM $TABLE_CONCERTS WHERE $COL_CONCERT_ID = ?
            """.trimIndent()
            var currentStock = -1

            db.rawQuery(query, arrayOf(concertID.toString())).use { cursor ->
                if(cursor.moveToFirst()){
                    currentStock = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STOCK))
                }

            }

            if(currentStock < quantity){
                return false
            }

            val transactionValues = ContentValues().apply {
                put(COL_TRANS_USER_ID, userID)
                put(COL_TRANS_CONCERT_ID, concertID)
                put(COL_QUANTITY, quantity)
            }

            val insertResult = db.insert("[$TABLE_TRANSACTION]", null, transactionValues)

            if (insertResult == -1L) {
                return false
            }

            val newStock = currentStock - quantity
            val concertValues = ContentValues().apply {
                put(COL_STOCK, newStock)
            }

            val rowsUpdated = db.update(
                TABLE_CONCERTS,
                concertValues,
                "$COL_CONCERT_ID = ?",
                arrayOf(concertID.toString())
            )

            if (rowsUpdated <= 0) {
                return false
            }

            db.setTransactionSuccessful()
            return true
        }

        finally {
            db.endTransaction()
        }

    }

    fun getUserTransactions(userID: Int): List<TransactionItem>{
        val db = readableDatabase
        val query = """
            SELECT * FROM [$TABLE_TRANSACTION] t
            INNER JOIN $TABLE_CONCERTS c ON t.$COL_TRANS_CONCERT_ID = c.$COL_CONCERT_ID
            WHERE t.$COL_TRANS_USER_ID = ?
        """.trimIndent()
        val transactionList = mutableListOf<TransactionItem>()

        db.rawQuery(query, arrayOf(userID.toString())).use { cursor ->
            while(cursor.moveToNext()){
                val item = TransactionItem(
                    transactionID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TRANSACTION_ID)),
                    userId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TRANS_USER_ID)),
                    concertId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TRANS_CONCERT_ID)),
                    quantity = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUANTITY)),
                    concertTitle = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
                    artist = cursor.getString(cursor.getColumnIndexOrThrow(COL_ARTIST)),
                    venue = cursor.getString(cursor.getColumnIndexOrThrow(COL_VENUE)),
                    city = cursor.getString(cursor.getColumnIndexOrThrow(COL_CITY)),
                    date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                    image = cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE)),
                    price = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PRICE))
                )

                transactionList.add(item)
            }
        }

        return transactionList


    }

    fun updateTransactionQuantity(transactionID: Int, newQuantity: Int): Boolean{
        if(newQuantity <= 0){
            return false
        }


        val db = writableDatabase
        val transactionQuery = """
            SELECT $COL_QUANTITY, $COL_TRANS_CONCERT_ID
            FROM [$TABLE_TRANSACTION]
            WHERE $COL_TRANSACTION_ID = ?
        """.trimIndent()

        var oldQuantity = -1
        var concertID = -1

        db.beginTransaction()
        try{

            db.rawQuery(transactionQuery, arrayOf(transactionID.toString())).use { cursor ->
                if(cursor.moveToFirst()){
                    oldQuantity = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUANTITY))
                    concertID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TRANS_CONCERT_ID))

                }

                if(oldQuantity < 0 || concertID < 0){
                    return false
                }

                if (oldQuantity == newQuantity) {
                    db.setTransactionSuccessful()
                    return true
                }

            }

            val stockQuery = """
                SELECT $COL_STOCK FROM $TABLE_CONCERTS WHERE $COL_CONCERT_ID = ?
            """.trimIndent()

             var currentStock = -1

            db.rawQuery(stockQuery, arrayOf(concertID.toString())).use { cursor ->
                if(cursor.moveToFirst()){
                    currentStock = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STOCK))
                }
            }

            val quantityDiff = newQuantity - oldQuantity

            if(currentStock < quantityDiff){
                return false
            }


            val transValues = ContentValues().apply {
                put(COL_QUANTITY, newQuantity)
            }

            val transUpdated = db.update(
                "[$TABLE_TRANSACTION]",
                transValues,
                "$COL_TRANSACTION_ID = ?",
                arrayOf(transactionID.toString())
            )

            if (transUpdated <= 0) {
                return false
            }

            val concertValues = ContentValues().apply {
                put(COL_STOCK, currentStock - quantityDiff)
            }

            val stockUpdated = db.update(
                TABLE_CONCERTS,
                concertValues,
                "$COL_CONCERT_ID = ?",
                arrayOf(concertID.toString())
            )

            if(stockUpdated <= 0){
                return false
            }


            db.setTransactionSuccessful()
            return true
        }

        finally {
            db.endTransaction()
        }



    }

    fun deleteTransaction(transactionID: Int): Boolean{
        val db = writableDatabase

        db.beginTransaction()
        try{
            val transQuery = """
            SELECT $COL_QUANTITY, $COL_TRANS_CONCERT_ID
            FROM [$TABLE_TRANSACTION] 
            WHERE $COL_TRANSACTION_ID = ?
            """.trimIndent()

            var deletedQuantity = -1
            var concertID = -1

            db.rawQuery(transQuery, arrayOf(transactionID.toString())).use { cursor ->
                if(cursor.moveToFirst()){
                    deletedQuantity = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUANTITY))
                    concertID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TRANS_CONCERT_ID))
                }
            }

            if(deletedQuantity < 0 || concertID < 0){
                return false
            }

            val transactionDeleted = db.delete(
                "[$TABLE_TRANSACTION]",
                "$COL_TRANSACTION_ID = ?",
                arrayOf(transactionID.toString())
            )

            if(transactionDeleted <= 0){
                return false
            }

            val stockQuery = """
                SELECT $COL_STOCK FROM $TABLE_CONCERTS WHERE $COL_CONCERT_ID = ?
            """.trimIndent()

            var currentStock = -1

            db.rawQuery(stockQuery, arrayOf(concertID.toString())).use { cursor ->
                if(cursor.moveToFirst()){
                    currentStock = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STOCK))
                }
            }

            if(currentStock < 0){
                return false
            }

            val newStock = ContentValues().apply {
                put(COL_STOCK, currentStock + deletedQuantity)
            }



            val stockUpdated = db.update(
                TABLE_CONCERTS,
                newStock,
                "$COL_CONCERT_ID = ?",
                arrayOf(concertID.toString())

            )

            if(stockUpdated <= 0){
                return false
            }

            db.setTransactionSuccessful()
            return true
        }

        finally {
            db.endTransaction()
        }
    }

}