package com.example.billspiliter

import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.billspiliter.data.*
import com.example.billspiliter.databinding.ActivityAddExpenseBinding
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddExpenseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddExpenseBinding
    private var tripId: Int = -1
    private var shareCode: String? = null
    private var members: List<Member> = emptyList()

    // store selected memberIds for this expense
    private val selectedParticipantIds = linkedSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tripId = intent.getIntExtra("trip_id", -1)
        shareCode = intent.getStringExtra("shareCode")

        if (tripId == -1) {
            Toast.makeText(this, "Invalid Trip ID.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val db = (application as TripApp).database
        val memberDao = db.memberDao()
        val expenseDao = db.expenseDao()
        val participantDao = db.expenseParticipantDao()

        // load members -> spinner + default selection
        lifecycleScope.launch {
            members = withContext(Dispatchers.IO) { memberDao.getMembersForTripDirect(tripId) }
            if (members.isEmpty()) {
                Toast.makeText(this@AddExpenseActivity, "Add members first.", Toast.LENGTH_LONG).show()
                binding.buttonSaveExpense.isEnabled = false
                binding.buttonSelectParticipants.isEnabled = false
                return@launch
            }

            // PaidBy spinner
            val adapter = ArrayAdapter(
                this@AddExpenseActivity,
                android.R.layout.simple_spinner_item,
                members.map { it.name }
            ).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            binding.spinnerPaidBy.adapter = adapter

            // default: nothing selected -> treat as “all members”
            updateSelectedParticipantsSummary()
        }

        // open multi-select dialog
        binding.buttonSelectParticipants.setOnClickListener {
            val names = members.map { it.name }.toTypedArray()
            val checked = BooleanArray(members.size) { i ->
                selectedParticipantIds.contains(members[i].memberId)
            }

            AlertDialog.Builder(this)
                .setTitle("Select participants")
                .setMultiChoiceItems(names, checked) { _, which, isChecked ->
                    val id = members[which].memberId
                    if (isChecked) selectedParticipantIds.add(id) else selectedParticipantIds.remove(id)
                }
                .setPositiveButton("OK") { _, _ -> updateSelectedParticipantsSummary() }
                .setNegativeButton("Clear") { _, _ ->
                    selectedParticipantIds.clear()
                    updateSelectedParticipantsSummary()
                }
                .show()
        }

        binding.buttonSaveExpense.setOnClickListener {
            val desc = binding.editTextDescription.text.toString().trim()
            val amount = binding.editTextAmount.text.toString().toDoubleOrNull()
            val payerIdx = binding.spinnerPaidBy.selectedItemPosition

            var ok = true
            if (desc.isEmpty()) {
                binding.editTextDescription.error = "Required"
                ok = false
            }
            if (amount == null || amount <= 0) {
                binding.editTextAmount.error = "Enter valid amount"
                ok = false
            }
            if (payerIdx !in members.indices) {
                Toast.makeText(this, "Pick who paid", Toast.LENGTH_SHORT).show()
                ok = false
            }
            if (!ok) return@setOnClickListener

            // if none selected, treat as all members
            val participants: Set<Int> =
                if (selectedParticipantIds.isEmpty()) members.map { it.memberId }.toSet()
                else selectedParticipantIds.toSet()

            // 👇 timestamp auto-fills with current time
            val expense = Expense(
                expenseId = 0,
                amount = amount!!,
                description = desc,
                paidById = members[payerIdx].memberId,
                tripId = tripId,
                timestamp = System.currentTimeMillis()
            )

            lifecycleScope.launch {
                try {
                    // insert expense
                    val rowId = withContext(Dispatchers.IO) { expenseDao.insert(expense) }
                    val expenseId = rowId.toInt()

                    // save participants mapping
                    val records = participants.map { mid -> ExpenseParticipant(expenseId = expenseId, memberId = mid) }
                    withContext(Dispatchers.IO) { participantDao.insertParticipants(records) }

                    // (Optional) also push to Firebase if trip is shared
                    shareCode?.takeIf { it.isNotBlank() }?.let { code ->
                        val expenseForFirebase = expense.copy(expenseId = expenseId)
                        withContext(Dispatchers.IO) {
                            val ref = FirebaseDatabase.getInstance().reference
                                .child("sharedTrips").child(code)
                            ref.child("expenses").child(expenseId.toString()).setValue(expenseForFirebase)
                            ref.child("expenseParticipants").child(expenseId.toString())
                                .setValue(participants.toList())
                        }
                    }

                    Toast.makeText(this@AddExpenseActivity, "Expense added", Toast.LENGTH_SHORT).show()
                    finish()
                } catch (e: Exception) {
                    Log.e("AddExpenseActivity", "Save failed", e)
                    Toast.makeText(this@AddExpenseActivity, "Failed to save expense", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun updateSelectedParticipantsSummary() {
        val text = if (selectedParticipantIds.isEmpty()) {
            "Participants: All members"
        } else {
            val names = members.filter { selectedParticipantIds.contains(it.memberId) }.joinToString { it.name }
            "Participants: $names"
        }
        binding.textSelectedParticipants.text = text
    }
}
