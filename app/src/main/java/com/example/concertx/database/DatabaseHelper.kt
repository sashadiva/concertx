package com.example.concertx.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.concertx.model.Concert
import com.example.concertx.model.Transaction
import com.example.concertx.model.TransactionItem
import com.example.concertx.model.User

/** Tabel dan kolom mengikuti ERD di soal. */
class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "concertx.db", null, 1) {

    private companion object {
        const val USERS = "Users"
        const val CONCERTS = "Concerts"
        // "Transaction" adalah kata khusus SQL, jadi harus diberi tanda kutip
        const val TRANSACTIONS = "\"Transaction\""
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE Users (
                UserID INTEGER PRIMARY KEY AUTOINCREMENT,
                Email VARCHAR(255) NOT NULL,
                Username VARCHAR(255) NOT NULL UNIQUE COLLATE NOCASE,
                PhoneNumber VARCHAR(255) NOT NULL,
                Password VARCHAR(255) NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE Concerts (
                ConcertID INTEGER PRIMARY KEY,
                Title VARCHAR(255) NOT NULL,
                Artist VARCHAR(255) NOT NULL,
                Venue VARCHAR(255) NOT NULL,
                City VARCHAR(255) NOT NULL,
                Latitude REAL NOT NULL,
                Longitude REAL NOT NULL,
                Date VARCHAR(255) NOT NULL,
                Price INTEGER NOT NULL,
                Image VARCHAR(255) NOT NULL,
                Description VARCHAR(255) NOT NULL,
                Stock INTEGER NOT NULL CHECK (Stock >= 0)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE "Transaction" (
                TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
                UserId INTEGER NOT NULL REFERENCES Users(UserID) ON DELETE CASCADE,
                ConcertId INTEGER NOT NULL REFERENCES Concerts(ConcertID),
                Quantity INTEGER NOT NULL CHECK (Quantity > 0)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS \"Transaction\"")
        db.execSQL("DROP TABLE IF EXISTS Concerts")
        db.execSQL("DROP TABLE IF EXISTS Users")
        onCreate(db)
    }

    // ==================== USERS ====================

    /** Mengembalikan UserID baru, atau -1 kalau gagal (misalnya username sudah ada). */
    fun insertUser(user: User): Long =
        writableDatabase.insert(USERS, null, userValues(user))

    fun getUserById(id: Int): User? =
        query(USERS, "UserID = ?", arrayOf(id.toString())) { it.toUser() }.firstOrNull()

    fun getUserByUsername(username: String): User? =
        query(USERS, "Username = ?", arrayOf(username)) { it.toUser() }.firstOrNull()

    fun updateUser(user: User): Boolean =
        writableDatabase.update(USERS, userValues(user), "UserID = ?", arrayOf(user.userID.toString())) > 0

    fun deleteUser(id: Int): Boolean =
        writableDatabase.delete(USERS, "UserID = ?", arrayOf(id.toString())) > 0

    // ==================== CONCERTS ====================

    /**
     * Dipakai untuk data dari JSON API. Kalau ConcertID sudah ada, data diabaikan
     * supaya Stock yang sudah berkurang tidak kembali ke angka awal.
     */
    fun insertConcert(concert: Concert): Long =
        writableDatabase.insertWithOnConflict(
            CONCERTS, null, concertValues(concert), SQLiteDatabase.CONFLICT_IGNORE
        )

    fun getAllConcerts(): List<Concert> = query(CONCERTS) { it.toConcert() }

    fun getConcertById(id: Int): Concert? =
        query(CONCERTS, "ConcertID = ?", arrayOf(id.toString())) { it.toConcert() }.firstOrNull()

    /** Cari berdasarkan title, artist, atau city (tidak membedakan huruf besar/kecil). */
    fun searchConcerts(keyword: String): List<Concert> {
        val pattern = "%${keyword.trim()}%"
        return query(
            CONCERTS, "Title LIKE ? OR Artist LIKE ? OR City LIKE ?",
            arrayOf(pattern, pattern, pattern)
        ) { it.toConcert() }
    }

    fun updateConcert(concert: Concert): Boolean =
        writableDatabase.update(
            CONCERTS, concertValues(concert), "ConcertID = ?", arrayOf(concert.concertID.toString())
        ) > 0

    /** Gagal (false) kalau konser sudah punya transaksi. */
    fun deleteConcert(id: Int): Boolean = try {
        writableDatabase.delete(CONCERTS, "ConcertID = ?", arrayOf(id.toString())) > 0
    } catch (e: SQLiteConstraintException) {
        false
    }

    // ==================== TRANSACTION ====================

    /** Beli tiket dan kurangi Stock. false kalau quantity tidak valid atau stok kurang. */
    fun insertTransaction(userId: Int, concertId: Int, quantity: Int): Boolean =
        runInTransaction { db ->
            val concert = getConcertById(concertId)
            if (concert == null || quantity <= 0 || quantity > concert.stock) {
                false
            } else {
                changeStock(db, concertId, -quantity)
                val values = ContentValues().apply {
                    put("UserId", userId)
                    put("ConcertId", concertId)
                    put("Quantity", quantity)
                }
                db.insert(TRANSACTIONS, null, values) != -1L
            }
        }

    fun getTransactionById(id: Int): Transaction? =
        query(TRANSACTIONS, "TransactionID = ?", arrayOf(id.toString())) {
            it.toTransaction()
        }.firstOrNull()

    fun getUserTransactions(userId: Int): List<TransactionItem> {
        val query = """
            SELECT t.TransactionID, t.UserId, t.ConcertId, t.Quantity,
                   c.Title, c.Artist, c.Venue, c.City, c.Date, c.Image, c.Price
            FROM "Transaction" t
            INNER JOIN Concerts c ON t.ConcertId = c.ConcertID
            WHERE t.UserId = ?
        """.trimIndent()

        val list = mutableListOf<TransactionItem>()
        readableDatabase.rawQuery(query, arrayOf(userId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    TransactionItem(
                        transactionID = cursor.number("TransactionID"),
                        userId = cursor.number("UserId"),
                        concertId = cursor.number("ConcertId"),
                        quantity = cursor.number("Quantity"),
                        concertTitle = cursor.text("Title"),
                        artist = cursor.text("Artist"),
                        venue = cursor.text("Venue"),
                        city = cursor.text("City"),
                        date = cursor.text("Date"),
                        image = cursor.text("Image"),
                        price = cursor.number("Price")
                    )
                )
            }
        }
        return list
    }

    /** Stock ikut disesuaikan dengan selisih quantity. */
    fun updateTransactionQuantity(id: Int, quantity: Int): Boolean = runInTransaction { db ->
        val old = getTransactionById(id)
        val concert = old?.let { getConcertById(it.concertId) }
        if (old == null || concert == null || quantity <= 0 ||
            quantity - old.quantity > concert.stock
        ) {
            false
        } else {
            changeStock(db, old.concertId, old.quantity - quantity)
            val values = ContentValues().apply { put("Quantity", quantity) }
            db.update(TRANSACTIONS, values, "TransactionID = ?", arrayOf(id.toString())) > 0
        }
    }

    /** Hapus transaksi dan kembalikan Stock. */
    fun deleteTransaction(id: Int): Boolean = runInTransaction { db ->
        val old = getTransactionById(id)
        if (old == null) {
            false
        } else {
            changeStock(db, old.concertId, old.quantity)
            db.delete(TRANSACTIONS, "TransactionID = ?", arrayOf(id.toString())) > 0
        }
    }

    // ==================== HELPER ====================

    private fun changeStock(db: SQLiteDatabase, concertId: Int, change: Int) {
        db.execSQL(
            "UPDATE Concerts SET Stock = Stock + ? WHERE ConcertID = ?",
            arrayOf<Any>(change, concertId)
        )
    }

    /** Perubahan disimpan hanya kalau block mengembalikan true. */
    private fun runInTransaction(block: (SQLiteDatabase) -> Boolean): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val success = block(db)
            if (success) db.setTransactionSuccessful()
            return success
        } finally {
            db.endTransaction()
        }
    }

    private fun <T> query(
        table: String,
        where: String? = null,
        args: Array<String>? = null,
        map: (Cursor) -> T
    ): List<T> {
        val result = mutableListOf<T>()
        readableDatabase.query(table, null, where, args, null, null, null).use { cursor ->
            while (cursor.moveToNext()) result.add(map(cursor))
        }
        return result
    }

    private fun Cursor.text(column: String) = getString(getColumnIndexOrThrow(column))
    private fun Cursor.number(column: String) = getInt(getColumnIndexOrThrow(column))
    private fun Cursor.decimal(column: String) = getDouble(getColumnIndexOrThrow(column))

    private fun userValues(user: User) = ContentValues().apply {
        put("Email", user.email)
        put("Username", user.username)
        put("PhoneNumber", user.phoneNumber)
        put("Password", user.password)
    }

    private fun concertValues(concert: Concert) = ContentValues().apply {
        put("ConcertID", concert.concertID)
        put("Title", concert.title)
        put("Artist", concert.artist)
        put("Venue", concert.venue)
        put("City", concert.city)
        put("Latitude", concert.latitude)
        put("Longitude", concert.longitude)
        put("Date", concert.date)
        put("Price", concert.price)
        put("Image", concert.image)
        put("Description", concert.description)
        put("Stock", concert.stock)
    }

    private fun Cursor.toUser() = User(
        userID = number("UserID"),
        email = text("Email"),
        username = text("Username"),
        phoneNumber = text("PhoneNumber"),
        password = text("Password")
    )

    private fun Cursor.toConcert() = Concert(
        concertID = number("ConcertID"),
        title = text("Title"),
        artist = text("Artist"),
        venue = text("Venue"),
        city = text("City"),
        latitude = decimal("Latitude"),
        longitude = decimal("Longitude"),
        date = text("Date"),
        price = number("Price"),
        image = text("Image"),
        description = text("Description"),
        stock = number("Stock")
    )

    private fun Cursor.toTransaction() = Transaction(
        transactionID = number("TransactionID"),
        userId = number("UserId"),
        concertId = number("ConcertId"),
        quantity = number("Quantity")
    )
}