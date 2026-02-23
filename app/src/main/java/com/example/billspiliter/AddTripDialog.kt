package com.example.billspiliter

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
import com.example.billspiliter.databinding.DialogAddTripBinding

class AddTripDialog(
    context: Context,
    private val onTripAdded: (String) -> Unit
) {
    private val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_trip, null)
    private val inputField = dialogView.findViewById<EditText>(R.id.editTripName)

    fun show() {
        AlertDialog.Builder(dialogView.context)
            .setTitle("Add Trip")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val tripName = inputField.text.toString().trim()
                if (tripName.isNotEmpty()) {
                    onTripAdded(tripName)
                } else {
                    Toast.makeText(dialogView.context, "Trip name cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
