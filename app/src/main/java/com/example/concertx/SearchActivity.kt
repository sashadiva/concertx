package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.adapter.ConcertAdapter
import com.example.concertx.database.DatabaseHelper

class SearchActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)
        applyInsets(findViewById<View>(R.id.root))

        val db = DatabaseHelper(this)
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val ivClear = findViewById<ImageView>(R.id.ivClear)
        val tvEmpty = findViewById<TextView>(R.id.tvEmpty)
        val rv = findViewById<RecyclerView>(R.id.rvResults)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        val adapter = ConcertAdapter(db.getAllConcerts()) { concert ->
            val intent = Intent(this, ConcertDetailsActivity::class.java)
            intent.putExtra(ConcertDetailsActivity.EXTRA_CONCERT_ID, concert.concertID)
            startActivity(intent)
        }
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        fun refresh(keyword: String) {
            val trimmed = keyword.trim()
            val result = db.searchConcerts(trimmed)
            adapter.submit(result)
            tvEmpty.visibility = if (result.isEmpty()) View.VISIBLE else View.GONE
            rv.visibility = if (result.isEmpty()) View.GONE else View.VISIBLE
            ivClear?.visibility = if (keyword.isNotEmpty()) View.VISIBLE else View.GONE
        }

        ivClear?.setOnClickListener {
            etSearch.setText("")
        }

        etSearch.doAfterTextChanged { refresh(it?.toString() ?: "") }
        refresh("")
    }
}
