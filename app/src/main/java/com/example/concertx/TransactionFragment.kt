package com.example.concertx

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.adapter.TransactionAdapter
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.model.TransactionItem

class TransactionFragment : Fragment(R.layout.fragment_transaction) {

    private lateinit var db: DatabaseHelper
    private lateinit var session: SessionManager
    private lateinit var adapter: TransactionAdapter
    private lateinit var rvTransactions: RecyclerView
    private lateinit var tvEmpty: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db = DatabaseHelper(requireContext())
        session = SessionManager(requireContext())

        rvTransactions = view.findViewById(R.id.rvTransactions)
        tvEmpty = view.findViewById(R.id.tvEmptyTransactions)

        adapter = TransactionAdapter(
            items = emptyList(),
            onSaveQuantity = { item, newQuantity -> handleSaveQuantity(item, newQuantity) },
            onDeleteOrder = { item -> confirmDeleteOrder(item) }
        )

        rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        rvTransactions.adapter = adapter

        loadTransactions()
    }

    override fun onResume() {
        super.onResume()
        loadTransactions()
    }

    private fun loadTransactions() {
        val userId = session.userId
        val orders = if (userId > 0) db.getUserTransactions(userId) else emptyList()
        adapter.updateData(orders)

        tvEmpty.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
        rvTransactions.visibility = if (orders.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun handleSaveQuantity(item: TransactionItem, newQuantity: Int): Boolean {
        if (newQuantity <= 0) return false
        if (newQuantity == item.quantity) {
            loadTransactions()
            return true
        }

        val updated = db.updateTransactionQuantity(item.transactionID, newQuantity)
        if (updated) {
            requireContext().toast("Order updated to $newQuantity ticket(s)")
            loadTransactions()
            return true
        }
        return false
    }

    private fun confirmDeleteOrder(item: TransactionItem) {
        AlertDialog.Builder(requireContext())
            .setTitle("Cancel Order")
            .setMessage("Remove ${item.concertTitle} (${item.quantity} ticket(s)) from your orders?")
            .setPositiveButton("Delete") { _, _ ->
                if (db.deleteTransaction(item.transactionID)) {
                    requireContext().toast("Order deleted")
                    loadTransactions()
                } else {
                    requireContext().toast("Failed to delete order")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}