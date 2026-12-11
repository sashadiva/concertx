package com.example.concertx.adapter

import android.content.Context
import android.content.res.ColorStateList
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.concertx.R
import com.example.concertx.model.TransactionItem
import java.text.NumberFormat
import java.util.Locale

class TransactionAdapter(
    private var items: List<TransactionItem>,
    private val onSaveQuantity: (item: TransactionItem, newQuantity: Int) -> Boolean,
    private val onDeleteOrder: (item: TransactionItem) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.ViewHolder>() {

    private var editingTransactionId: Int? = null

    fun updateData(newItems: List<TransactionItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivPoster: ImageView = itemView.findViewById(R.id.ivPoster)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val tvVenueCity: TextView = itemView.findViewById(R.id.tvVenueCity)
        private val tvUnitPrice: TextView = itemView.findViewById(R.id.tvUnitPrice)
        private val tvTotalPrice: TextView = itemView.findViewById(R.id.tvTotalPrice)
        private val btnEdit: ImageButton = itemView.findViewById(R.id.btnEdit)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)

        private val tvQuantityDisplay: TextView = itemView.findViewById(R.id.tvQuantityDisplay)
        private val layoutEditStepper: LinearLayout = itemView.findViewById(R.id.layoutEditStepper)
        private val btnDecrease: Button = itemView.findViewById(R.id.btnDecrease)
        private val etQuantity: EditText = itemView.findViewById(R.id.etQuantity)
        private val btnIncrease: Button = itemView.findViewById(R.id.btnIncrease)

        private var watcher: TextWatcher? = null

        fun bind(item: TransactionItem) {
            val ctx = itemView.context
            tvTitle.text = item.concertTitle
            tvDate.text = item.date
            tvVenueCity.text = "${item.venue}, ${item.city}"
            tvUnitPrice.text = formatIdr(item.price)
            tvQuantityDisplay.text = item.quantity.toString()

            val resId = getLocalDrawableResId(ctx, item.image, item.artist)
            Glide.with(ctx)
                .load(resId)
                .centerCrop()
                .into(ivPoster)

            val isEditing = editingTransactionId == item.transactionID
            applyEditModeUi(isEditing, item)

            btnEdit.setOnClickListener {
                if (editingTransactionId == item.transactionID) {
                    attemptSave(item)
                } else {
                    editingTransactionId = item.transactionID
                    notifyDataSetChanged()
                }
            }

            btnDecrease.setOnClickListener {
                etQuantity.error = null
                val current = etQuantity.text.toString().trim().toIntOrNull() ?: item.quantity
                if (current > 1) {
                    etQuantity.setText((current - 1).toString())
                    etQuantity.setSelection(etQuantity.text.length)
                }
            }

            btnIncrease.setOnClickListener {
                etQuantity.error = null
                val current = etQuantity.text.toString().trim().toIntOrNull() ?: item.quantity
                etQuantity.setText((current + 1).toString())
                etQuantity.setSelection(etQuantity.text.length)
            }

            etQuantity.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    attemptSave(item)
                    true
                } else {
                    false
                }
            }

            btnDelete.setOnClickListener {
                onDeleteOrder(item)
            }
        }

        private fun attemptSave(item: TransactionItem) {
            val rawInput = etQuantity.text.toString().trim()
            if (rawInput.isEmpty()) {
                etQuantity.error = "Quantity must be filled"
                etQuantity.requestFocus()
                return
            }

            val enteredQty = rawInput.toIntOrNull()
            if (enteredQty == null || enteredQty <= 0) {
                etQuantity.error = "Quantity must be greater than 0"
                etQuantity.requestFocus()
                return
            }

            if (onSaveQuantity(item, enteredQty)) {
                etQuantity.error = null
                editingTransactionId = null
            } else {
                etQuantity.error = "Exceeds available stock"
                etQuantity.requestFocus()
            }
        }

        private fun applyEditModeUi(isEditing: Boolean, item: TransactionItem) {
            val ctx = itemView.context
            btnEdit.isSelected = isEditing
            val tintColor = if (isEditing) R.color.cx_white else R.color.cx_ink
            btnEdit.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, tintColor))

            watcher?.let { etQuantity.removeTextChangedListener(it) }
            etQuantity.error = null

            if (isEditing) {
                tvQuantityDisplay.visibility = View.GONE
                layoutEditStepper.visibility = View.VISIBLE
                etQuantity.setText(item.quantity.toString())
                etQuantity.setSelection(etQuantity.text.length)
                tvTotalPrice.text = formatIdr(item.price * item.quantity)

                watcher = object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                    override fun afterTextChanged(s: Editable?) {
                        val typed = s?.toString()?.trim()?.toIntOrNull() ?: 0
                        tvTotalPrice.text = formatIdr(item.price * typed)
                    }
                }
                etQuantity.addTextChangedListener(watcher)
            } else {
                layoutEditStepper.visibility = View.GONE
                tvQuantityDisplay.visibility = View.VISIBLE
                tvTotalPrice.text = formatIdr(item.totalPrice)
            }
        }

        private fun getLocalDrawableResId(context: Context, imageStr: String, artistStr: String): Int {
            var name = imageStr.lowercase().substringAfterLast('/').substringBefore('.')
            var resId = context.resources.getIdentifier(name, "drawable", context.packageName)
            if (resId != 0) return resId

            name = artistStr.lowercase().trim().replace(" ", "_").replace("-", "_")
            resId = context.resources.getIdentifier(name, "drawable", context.packageName)
            if (resId != 0) return resId

            return R.mipmap.ic_launcher
        }

        private fun formatIdr(amount: Int): String {
            val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
            return "IDR ${formatter.format(amount)}"
        }
    }
}
