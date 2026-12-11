package com.example.concertx

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.bumptech.glide.Glide
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.model.Concert
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.text.NumberFormat
import java.util.Locale

class ConcertDetailsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CONCERT_ID = "CONCERT_ID"
        private const val GIST_URL =
            "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
    }

    private lateinit var db: DatabaseHelper
    private lateinit var session: SessionManager
    private lateinit var concert: Concert
    private lateinit var mapView: MapView

    private lateinit var etQuantity: EditText
    private lateinit var tvTotalAmount: TextView
    private lateinit var btnDecrease: Button
    private lateinit var btnIncrease: Button
    private lateinit var btnBuyTicket: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = "ConcertX-Android/1.0 (BINUS-MTS-Project)"
        osmConfig.osmdroidBasePath = cacheDir
        osmConfig.osmdroidTileCache = java.io.File(cacheDir, "tiles")

        setContentView(R.layout.activity_concert_details)
        applyInsets(findViewById<View>(R.id.root))

        db = DatabaseHelper(this)
        session = SessionManager(this)

        bindViews()
        setupListeners()

        val concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)
        val loadedConcert = db.getConcertById(concertId)
        if (loadedConcert != null) {
            concert = loadedConcert
            populateConcertDetails()
            setupMap()
        }

        fetchConcertDetails(concertId)
    }

    private fun fetchConcertDetails(concertId: Int) {
        val queue = Volley.newRequestQueue(applicationContext)
        val jsonArrayRequest = JsonArrayRequest(
            Request.Method.GET,
            GIST_URL,
            null,
            { response ->
                if (isDestroyed || isFinishing) return@JsonArrayRequest

                for (i in 0 until response.length()) {
                    val obj = response.getJSONObject(i)
                    val id = if (obj.has("concertId")) obj.getInt("concertId") else obj.getInt("concertID")
                    if (id == concertId) {
                        val fetchedConcert = Concert(
                            concertID = id,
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
                        db.insertConcert(fetchedConcert)
                        val updated = db.getConcertById(concertId) ?: fetchedConcert
                        concert = updated
                        populateConcertDetails()
                        setupMap()
                        return@JsonArrayRequest
                    }
                }
            },
            { _ ->
                if (isDestroyed || isFinishing) return@JsonArrayRequest
                val local = db.getConcertById(concertId)
                if (local != null) {
                    concert = local
                    populateConcertDetails()
                    setupMap()
                } else {
                    toast("Concert not found")
                    finish()
                }
            }
        )
        queue.add(jsonArrayRequest)
    }

    private fun bindViews() {
        mapView = findViewById(R.id.mapView)
        etQuantity = findViewById(R.id.etQuantity)
        tvTotalAmount = findViewById(R.id.tvTotalAmount)
        btnDecrease = findViewById(R.id.btnDecrease)
        btnIncrease = findViewById(R.id.btnIncrease)
        btnBuyTicket = findViewById(R.id.btnBuyTicket)
    }

    private fun populateConcertDetails() {
        if (!::concert.isInitialized) return

        findViewById<TextView>(R.id.tvCityBadge).text = concert.city
        findViewById<TextView>(R.id.tvArtist).text = concert.artist
        findViewById<TextView>(R.id.tvTitle).text = concert.title
        findViewById<TextView>(R.id.tvDescription).text = concert.description
        findViewById<TextView>(R.id.tvDate).text = concert.date
        findViewById<TextView>(R.id.tvVenue).text = concert.venue
        findViewById<TextView>(R.id.tvCity).text = concert.city
        findViewById<TextView>(R.id.tvPrice).text = formatIdr(concert.price)

        val resId = getLocalDrawableResId(this, concert)
        Glide.with(this)
            .load(resId)
            .centerCrop()
            .into(findViewById(R.id.ivPoster))

        setBuyButtonEnabled(false)
        tvTotalAmount.text = formatIdr(0)

        if (concert.stock <= 0) {
            btnBuyTicket.text = "SOLD OUT"
            etQuantity.isEnabled = false
            btnIncrease.isEnabled = false
            btnDecrease.isEnabled = false
        }
    }

    private fun setupMap() {
        if (!::concert.isInitialized) return

        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)

        val venuePoint = GeoPoint(concert.latitude, concert.longitude)
        mapView.controller.setZoom(15.5)
        mapView.controller.setCenter(venuePoint)

        mapView.overlays.clear()
        val marker = Marker(mapView).apply {
            position = venuePoint
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = concert.venue
            snippet = concert.city
        }
        mapView.overlays.add(marker)
        mapView.invalidate()
    }

    private fun setupListeners() {
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.tvOpenInMaps).setOnClickListener {
            if (!::concert.isInitialized) return@setOnClickListener
            val uri = Uri.parse(
                "geo:${concert.latitude},${concert.longitude}?q=${concert.latitude},${concert.longitude}(${Uri.encode(concert.venue)})"
            )
            val mapIntent = Intent(Intent.ACTION_VIEW, uri)
            if (mapIntent.resolveActivity(packageManager) != null) {
                startActivity(mapIntent)
            } else {
                toast("No maps application found")
            }
        }

        etQuantity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!::concert.isInitialized) return
                val qty = s?.toString()?.trim()?.toIntOrNull()
                val isValid = qty != null && qty > 0 && qty <= concert.stock
                setBuyButtonEnabled(isValid)
                tvTotalAmount.text = formatIdr(concert.price * (qty ?: 0))
            }
        })

        btnDecrease.setOnClickListener {
            val current = etQuantity.text.toString().trim().toIntOrNull() ?: 0
            if (current > 1) {
                etQuantity.setText((current - 1).toString())
                etQuantity.setSelection(etQuantity.text.length)
            } else {
                etQuantity.setText("")
            }
        }

        btnIncrease.setOnClickListener {
            if (!::concert.isInitialized) return@setOnClickListener
            val current = etQuantity.text.toString().trim().toIntOrNull() ?: 0
            if (current < concert.stock) {
                etQuantity.setText((current + 1).toString())
                etQuantity.setSelection(etQuantity.text.length)
            } else {
                toast("Only ${concert.stock} tickets available")
            }
        }

        btnBuyTicket.setOnClickListener {
            if (!::concert.isInitialized) return@setOnClickListener
            val rawInput = etQuantity.text.toString().trim()
            if (rawInput.isEmpty()) {
                toast("Quantity must be filled")
                return@setOnClickListener
            }

            val quantity = rawInput.toIntOrNull()
            if (quantity == null || quantity <= 0) {
                toast("Quantity must be greater than 0")
                return@setOnClickListener
            }

            if (quantity > concert.stock) {
                toast("Quantity exceeds available stock (${concert.stock})")
                return@setOnClickListener
            }

            val userId = session.userId
            if (userId <= 0 || db.getUserById(userId) == null) {
                toast("Please log in first")
                return@setOnClickListener
            }

            val success = db.insertTransaction(userId, concert.concertID, quantity)
            if (success) {
                toast("Successfully purchased $quantity ticket(s)!")
                finish()
            } else {
                toast("Failed to purchase tickets")
            }
        }
    }

    private fun getLocalDrawableResId(context: android.content.Context, concert: Concert): Int {
        var name = concert.image.lowercase().substringAfterLast('/').substringBefore('.')
        var resId = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (resId != 0) return resId

        name = concert.artist.lowercase().trim().replace(" ", "_").replace("-", "_")
        resId = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (resId != 0) return resId

        return R.mipmap.ic_launcher
    }

    private fun setBuyButtonEnabled(enabled: Boolean) {
        btnBuyTicket.isEnabled = enabled
        btnBuyTicket.alpha = if (enabled) 1.0f else 0.5f
    }

    private fun formatIdr(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
        return "IDR ${formatter.format(amount)}"
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }
}
