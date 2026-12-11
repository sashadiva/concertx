package com.example.concertx.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.concertx.R
import com.example.concertx.model.Concert
import java.text.NumberFormat
import java.util.Locale

class ConcertAdapter(
    private var items: List<Concert>,
    private val onClick: (Concert) -> Unit
) : RecyclerView.Adapter<ConcertAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val poster: ImageView = v.findViewById(R.id.ivPoster)
        val artist: TextView? = v.findViewById(R.id.tvArtist)
        val title: TextView = v.findViewById(R.id.tvTitle)
        val venue: TextView = v.findViewById(R.id.tvVenue)
        val date: TextView = v.findViewById(R.id.tvDate)
        val price: TextView? = v.findViewById(R.id.tvPrice)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_concert, parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val c = items[position]
        holder.artist?.text = c.artist
        holder.title.text = c.title
        holder.venue.text = if (c.city.isNotBlank()) "${c.venue}, ${c.city}" else c.venue
        holder.date.text = c.date
        holder.price?.text = formatIdr(c.price)

        val context = holder.itemView.context
        val resId = getLocalDrawableResId(context, c)
        Glide.with(holder.itemView).load(resId).centerCrop().into(holder.poster)

        holder.itemView.setOnClickListener { onClick(c) }
    }

    fun submit(newItems: List<Concert>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun getLocalDrawableResId(context: Context, concert: Concert): Int {
        var name = concert.image.lowercase().substringAfterLast('/').substringBefore('.')
        var resId = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (resId != 0) return resId

        name = concert.artist.lowercase().trim().replace(" ", "_").replace("-", "_")
        resId = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (resId != 0) return resId

        return R.mipmap.ic_launcher
    }

    private fun formatIdr(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
        return "IDR ${formatter.format(amount)}"
    }
}
