package com.example.billspiliter

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.billspiliter.data.Trip
import com.example.billspiliter.data.TripApp
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class JoinTripActivity : AppCompatActivity() {

    private lateinit var editTextCode: EditText
    private lateinit var buttonJoin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_join_trip)

        editTextCode = findViewById(R.id.editTextCode)
        buttonJoin = findViewById(R.id.buttonJoin)

        buttonJoin.setOnClickListener {
            val code = editTextCode.text.toString().trim().uppercase()

            if (code.isEmpty()) {
                Toast.makeText(this, "Enter a valid code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            FirebaseDatabase.getInstance().getReference("shared_trips")
                .child(code)
                .get()
                .addOnSuccessListener { snapshot ->
                    if (snapshot.exists()) {
                        val tripName = snapshot.child("name").value as? String
                        if (tripName != null) {
                            val trip = Trip(name = tripName)
                            lifecycleScope.launch(Dispatchers.IO) {
                                val tripDao = (application as TripApp).database.tripDao()
                                tripDao.insert(trip)
                                runOnUiThread {
                                    Toast.makeText(this@JoinTripActivity, "Trip joined!", Toast.LENGTH_SHORT).show()
                                    finish() // or redirect to TripListActivity
                                }
                            }
                        } else {
                            Toast.makeText(this, "Invalid trip data", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "No trip found with this code", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to connect to Firebase", Toast.LENGTH_SHORT).show()
                }
        }
    }
}
