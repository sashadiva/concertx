package com.example.concertx

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.concertx.database.DatabaseHelper

class ProfileFragment : Fragment(R.layout.fragment_profile) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val user = DatabaseHelper(requireContext())
            .getUserById(SessionManager(requireContext()).userId)
        if (user == null) {
            logout()
            return
        }

        view.findViewById<TextView>(R.id.tvUsername).text = user.username
        view.findViewById<TextView>(R.id.tvEmail).text = user.email
        view.findViewById<TextView>(R.id.tvPhoneNumber).text = user.phoneNumber

        view.findViewById<Button>(R.id.btnLogout).setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Log Out") { _, _ -> logout() }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun logout() {
        SessionManager(requireContext()).clearSession()
        requireActivity().openAsNewRoot(LoginActivity::class.java)
    }
}
