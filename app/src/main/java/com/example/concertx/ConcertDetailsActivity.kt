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

        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_concert_details)
        applyInsets(findViewById<View>(R.id.root))

        db = DatabaseHelper(this)
        session = SessionManager(this)

        val concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)
        val loadedConcert = db.getConcertById(concertId)
        if (loadedConcert == null) {
            toast("Concert not found")
            finish()
            return
        }
        concert = loadedConcert

        bindViews()
        populateConcertDetails()
        setupMap()
        setupListeners()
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
        findViewById<TextView>(R.id.tvCityBadge).text = concert.city
        findViewById<TextView>(R.id.tvArtist).text = concert.artist
        findViewById<TextView>(R.id.tvTitle).text = concert.title
        findViewById<TextView>(R.id.tvDescription).text = concert.description
        findViewById<TextView>(R.id.tvDate).text = concert.date
        findViewById<TextView>(R.id.tvVenue).text = concert.venue
        findViewById<TextView>(R.id.tvCity).text = concert.city
        findViewById<TextView>(R.id.tvPrice).text = formatIdr(concert.price)

        Glide.with(this)
            .load(concert.image)
            .centerCrop()
            .into(findViewById<ImageView>(R.id.ivPoster))

        // Buy button starts disabled until a valid quantity (1..stock) is entered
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
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)

        val venuePoint = GeoPoint(concert.latitude, concert.longitude)
        mapView.controller.setZoom(15.5)
        mapView.controller.setCenter(venuePoint)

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
            val current = etQuantity.text.toString().trim().toIntOrNull() ?: 0
            if (current < concert.stock) {
                etQuantity.setText((current + 1).toString())
                etQuantity.setSelection(etQuantity.text.length)
            } else {
                toast("Only ${concert.stock} tickets available")
            }
        }

        btnBuyTicket.setOnClickListener {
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

    private fun setBuyButtonEnabled(enabled: Boolean) {
        btnBuyTicket.isEnabled = enabled
        btnBuyTicket.alpha = if (enabled) 1.0f else 0.5f
    }

    private fun formatIdr(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(Locale("in", "ID"))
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