package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.example.concertx.adapter.ConcertAdapter
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.model.Concert

class HomeFragment : Fragment(R.layout.fragment_home) {

    private companion object {
        const val GIST_URL =
            "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
    }

    private lateinit var db: DatabaseHelper
    private lateinit var adapter: ConcertAdapter
    private lateinit var rvConcerts: RecyclerView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val safeContext = context ?: return
        db = DatabaseHelper(safeContext)

        rvConcerts = view.findViewById(R.id.rvConcerts)
        val ivSearch = view.findViewById<ImageView>(R.id.ivSearch)

        adapter = ConcertAdapter(db.getAllConcerts()) { concert ->
            val intent = Intent(requireContext(), ConcertDetailsActivity::class.java)
            intent.putExtra(ConcertDetailsActivity.EXTRA_CONCERT_ID, concert.concertID)
            startActivity(intent)
        }

        rvConcerts.layoutManager = LinearLayoutManager(requireContext())
        rvConcerts.adapter = adapter

        ivSearch?.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }

        fetchConcerts()
    }

    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized && ::db.isInitialized) {
            adapter.submit(db.getAllConcerts())
        }
    }

    private fun fetchConcerts() {
        val safeContext = context ?: return
        val queue = Volley.newRequestQueue(safeContext.applicationContext)
        val jsonArrayRequest = JsonArrayRequest(
            Request.Method.GET,
            GIST_URL,
            null,
            { response ->
                if (!isAdded) return@JsonArrayRequest

                for (i in 0 until response.length()) {
                    val obj = response.getJSONObject(i)
                    val concertId = if (obj.has("concertId")) obj.getInt("concertId") else obj.getInt("concertID")
                    val concert = Concert(
                        concertID = concertId,
                        title = obj.optString("title", ""),
                        artist = obj.optString("artist", ""),
                        venue = obj.optString("venue", ""),
                        city = obj.optString("city", ""),
                        latitude = obj.optDouble("latitude", 0.0),
                        longitude = obj.optDouble("longitude", 0.0),
                        date = obj.optString("date", ""),
                        price = obj.optInt("price", 0),
                        image = obj.optString("image", ""),
                        description = obj.optString("description", ""),
                        stock = obj.optInt("stock", 0)
                    )
                    db.insertConcert(concert)
                }

                adapter.submit(db.getAllConcerts())
            },
            { _ ->
                if (!isAdded) return@JsonArrayRequest
                adapter.submit(db.getAllConcerts())
            }
        )
        queue.add(jsonArrayRequest)
    }
}
