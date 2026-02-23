package com.example.billspiliter

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.billspiliter.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SplitSummaryActivity : AppCompatActivity() {

    private lateinit var textViewSummary: TextView
    private var tripId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_split_summary)

        textViewSummary = findViewById(R.id.textViewSummary)
        tripId = intent.getIntExtra("trip_id", -1)
        if (tripId == -1) {
            textViewSummary.text = "Invalid Trip ID"
            return
        }

        val db = (application as TripApp).database
        val expenseDao = db.expenseDao()
        val memberDao = db.memberDao()
        val participantDao = db.expenseParticipantDao()

        lifecycleScope.launch {
            // load members (list of Member)
            val members: List<Member> = withContext(Dispatchers.IO) {
                memberDao.getMembersForTripDirect(tripId)
            }

            // load expenses WITH member relation (convert Flow -> List using first())
            val expensesWithMember: List<ExpenseWithMember> = withContext(Dispatchers.IO) {
                // If your DAO method is named differently, change this line accordingly.
                expenseDao.getExpensesWithMemberFlow(tripId).first()
            }

            if (members.isEmpty()) {
                textViewSummary.text = "No members found."
                return@launch
            }

            // prepare net balance map (memberId -> balance)
            val net = mutableMapOf<Int, Double>().apply {
                members.forEach { this[it.memberId] = 0.0 }
            }

            // compute balances per expense
            withContext(Dispatchers.IO) {
                for (ewm in expensesWithMember) {
                    // unwrap actual Expense entity
                    val expense = ewm.expense

                    // get participant entities for this expense
                    val participantEntities: List<ExpenseParticipant> =
                        participantDao.getParticipantsForExpense(expense.expenseId)

                    // convert entities to memberId Int list
                    val participantIds: List<Int> = participantEntities.map { it.memberId }

                    // if no explicit participants were selected, default to all members
                    val finalParticipants: List<Int> =
                        participantIds.ifEmpty { members.map { it.memberId } }

                    val share = if (finalParticipants.isNotEmpty()) expense.amount / finalParticipants.size else 0.0

                    // add payer credit
                    net[expense.paidById] = (net[expense.paidById] ?: 0.0) + expense.amount

                    // subtract share from each participant
                    for (pid in finalParticipants) {
                        net[pid] = (net[pid] ?: 0.0) - share
                    }
                }
            }

            // build textual summary
            val sb = StringBuilder()
            for (m in members) {
                val diff = net[m.memberId] ?: 0.0
                val line = when {
                    diff > 0 -> "${m.name} gets back ₹%.2f".format(diff)
                    diff < 0 -> "${m.name} owes ₹%.2f".format(-diff)
                    else -> "${m.name} is settled"
                }
                sb.append(line).append('\n')
            }

            textViewSummary.text = sb.toString()
        }
    }
}
