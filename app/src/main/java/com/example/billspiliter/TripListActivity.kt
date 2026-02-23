package com.example.billspiliter

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.billspiliter.data.*
import com.example.billspiliter.databinding.ActivityTripListBinding
import com.example.billspiliter.sync.TripDetailActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext


class TripListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTripListBinding

    // ✅ Use default factory (AndroidViewModelFactory)
    private val viewModel: TripViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTripListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val db = (application as TripApp).database
        val tripDao = db.tripDao()
        val memberDao = db.memberDao()
        val expenseDao = db.expenseDao()

        val adapter = TripAdapter(
            onTripClick = { trip ->
                startActivity(Intent(this, TripDetailActivity::class.java).apply {
                    putExtra("trip_id", trip.tripId)
                })
            },
            onDeleteClick = { trip: Trip ->
                viewModel.deleteTrip(trip)
                Toast.makeText(this, "Trip deleted", Toast.LENGTH_SHORT).show()
            }
        )

        binding.recyclerViewTrips.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewTrips.adapter = adapter

        lifecycleScope.launch {
            viewModel.allTrips.collectLatest { trips ->
                adapter.submitList(trips)
            }
        }

        binding.fabAddTrip.setOnClickListener {
            AddTripDialog(this) { tripName ->
                val newTrip = Trip(name = tripName)
                viewModel.insertTrip(newTrip)
                Toast.makeText(this, "Trip Added: $tripName", Toast.LENGTH_SHORT).show()
            }.show()
        }

        val firebaseAuth = FirebaseAuth.getInstance()
        val database = FirebaseDatabase.getInstance().reference

        // 🔹 JOIN TRIP BY SHARE CODE
        binding.buttonJoinTrip.setOnClickListener {
            val input = EditText(this)
            input.hint = "Enter Trip Code"

            AlertDialog.Builder(this)
                .setTitle("Join Trip")
                .setView(input)
                .setPositiveButton("Join") { _, _ ->
                    val code = input.text.toString().uppercase().trim()
                    if (code.isEmpty()) {
                        Toast.makeText(this, "Code cannot be empty", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }

                    lifecycleScope.launch {
                        try {
                            val snapshot = database.child("sharedTrips").child(code).get().await()
                            if (!snapshot.exists()) {
                                Toast.makeText(this@TripListActivity, "Trip not found!", Toast.LENGTH_SHORT).show()
                                return@launch
                            }

                            val trip = snapshot.child("trip").getValue(Trip::class.java)
                            val members = snapshot.child("members").children.mapNotNull {
                                it.getValue(Member::class.java)
                            }
                            val expenses = snapshot.child("expenses").children.mapNotNull {
                                it.getValue(Expense::class.java)
                            }

                            if (trip != null) {
                                withContext(Dispatchers.IO) {
                                    val insertedId = tripDao.insertAndReturnId(
                                        trip.copy(tripId = 0, shareCode = code)
                                    ).toInt()

                                    members.forEach { member ->
                                        memberDao.insert(member.copy(tripId = insertedId))
                                    }

                                    expenses.forEach { expense ->
                                        expenseDao.insert(expense.copy(tripId = insertedId))
                                    }
                                }

                                Toast.makeText(
                                    this@TripListActivity,
                                    "Trip joined successfully!",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    this@TripListActivity,
                                    "Trip data is missing!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(
                                this@TripListActivity,
                                "Failed to join trip: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // 🔓 LOGOUT
        binding.buttonLogout.setOnClickListener {
            firebaseAuth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
