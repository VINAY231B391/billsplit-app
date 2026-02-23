package com.example.billspiliter.sync

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.billspiliter.AddMembersActivity
import com.example.billspiliter.MemberListActivity
import com.example.billspiliter.R
import com.example.billspiliter.SplitSummaryActivity
import com.example.billspiliter.data.Trip
import com.example.billspiliter.data.TripApp
import com.example.billspiliter.databinding.ActivityTripDetailBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first

class TripDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTripDetailBinding
    private var tripId: Int = -1
    private lateinit var trip: Trip

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTripDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tripId = intent.getIntExtra("trip_id", -1)
        if (tripId == -1) {
            Toast.makeText(this, "Invalid Trip ID", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val db = (application as TripApp).database
        val tripDao = db.tripDao()
        val memberDao = db.memberDao()
        val expenseDao = db.expenseDao()

        // Load trip name off main thread
        lifecycleScope.launch {
            trip = withContext(Dispatchers.IO) { tripDao.getTripById(tripId) }
            binding.textViewTripName.text = trip.name
        }

        // ADD MEMBER
        binding.buttonAddMember.setOnClickListener {
            val intent = Intent(this, AddMembersActivity::class.java)
            intent.putExtra("trip_id", tripId)
            intent.putExtra("shareCode", trip.shareCode)
            startActivity(intent)
        }

        // ADD EXPENSE (through member list first)
        binding.buttonAddExpense.setOnClickListener {
            val intent = Intent(this, MemberListActivity::class.java)
            intent.putExtra("trip_id", tripId)
            intent.putExtra("shareCode", trip.shareCode)
            startActivity(intent)
        }

        // VIEW SPLIT SUMMARY
        binding.buttonSplitSummary.setOnClickListener {
            val intent = Intent(this, SplitSummaryActivity::class.java)
            intent.putExtra("trip_id", tripId)
            startActivity(intent)
        }

        // DELETE TRIP
        binding.buttonDeleteTrip.setOnClickListener {
            lifecycleScope.launch {
                withContext(Dispatchers.IO) { tripDao.delete(trip) }
                Toast.makeText(this@TripDetailActivity, "Trip deleted", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
        val btnViewExpenses: Button = findViewById(R.id.btnViewExpenses)
        btnViewExpenses.setOnClickListener {
            val intent = Intent(this, ExpenseListActivity::class.java)
            intent.putExtra("trip_id", tripId)
            startActivity(intent)
        }


        // SHARE CODE
        binding.buttonShareCode.setOnClickListener {
            lifecycleScope.launch {
                try {
                    // fetch latest trip
                    trip = withContext(Dispatchers.IO) { tripDao.getTripById(tripId) }

                    // generate share code if missing
                    val shareCode = trip.shareCode ?: generateRandomCode().also { newCode ->
                        val updatedTrip = trip.copy(shareCode = newCode)
                        withContext(Dispatchers.IO) { tripDao.update(updatedTrip) }
                        trip = updatedTrip
                    }

                    // fetch members & expenses as *lists* (not Flow)
                    val members = withContext(Dispatchers.IO) {
                        memberDao.getMembersForTripDirect(tripId)
                    }
                    val expenses = withContext(Dispatchers.IO) {
                        expenseDao.getExpensesForTripDirect(tripId)   // <-- returns List<Expense>
                    }


                    // Upload to Firebase
                    FirebaseSyncHelper.uploadFullTrip(
                        context = this@TripDetailActivity,
                        shareCode = shareCode,
                        trip = trip,
                        members = members,
                        expenses = expenses
                    )

                    showShareCodePopup(shareCode)
                } catch (e: Exception) {
                    Toast.makeText(
                        this@TripDetailActivity,
                        "Upload failed: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun generateRandomCode(length: Int = 6): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        return (1..length).map { chars.random() }.joinToString("")
    }

    private fun showShareCodePopup(code: String) {
        AlertDialog.Builder(this)
            .setTitle("Trip Share Code")
            .setMessage("Share this code with others:\n\n$code")
            .setPositiveButton("OK", null)
            .show()
    }
}
